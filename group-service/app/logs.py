"""Logiranje zahtevkov s correlation ID-jem in pošiljanje logov v RabbitMQ (glej LOGGING.md).

- vsak zahtevek dobi correlation ID (glava X-Correlation-ID ali nov UUID), ki se vrne v odgovoru
  in se samodejno posreduje pri klicih drugih storitev (httpx event hook v clients.py)
- en log na zahtevek: v konzolo v obliki iz navodil, v RabbitMQ kot JSON (persistent)
- če RabbitMQ ni dosegljiv, storitev deluje naprej in log samo izpiše v konzolo
"""
import asyncio
import contextvars
import json
import logging
import os
import sys
import time
import uuid
from datetime import datetime, timezone

import aio_pika
import jwt
from fastapi import FastAPI, Request

RABBITMQ_URL = os.getenv("RABBITMQ_URL", "amqp://fairshare:fairshare_dev@localhost:5672")
EXCHANGE = "fairshare-logs"
QUEUE = "fairshare-logs-queue"
ROUTING_KEY = "logs"
HEADER = "X-Correlation-ID"
RETRY_SECONDS = 10  # po neuspeli povezavi z RabbitMQ počakamo, da zahtevki ne čakajo na timeout

# correlation ID trenutnega zahtevka (uporabi ga tudi httpx hook za klice drugih storitev)
correlation_id: contextvars.ContextVar[str] = contextvars.ContextVar("correlation_id", default="-")

_console = logging.getLogger("fairshare")
_console.setLevel(logging.INFO)
_console.propagate = False
_handler = logging.StreamHandler(sys.stdout)
_handler.setFormatter(logging.Formatter("%(message)s"))
_console.addHandler(_handler)

# ti klici niso zanimivi za loge
_SKIP_PATHS = ("/docs", "/openapi.json", "/redoc", "/favicon.ico", "/health")


class LogPublisher:
    """Ena (robustna) povezava z RabbitMQ za celo storitev."""

    def __init__(self) -> None:
        self._connection: aio_pika.abc.AbstractRobustConnection | None = None
        self._exchange: aio_pika.abc.AbstractExchange | None = None
        self._lock = asyncio.Lock()
        self._retry_after = 0.0
        self._tasks: set[asyncio.Task] = set()

    async def _ensure(self) -> aio_pika.abc.AbstractExchange | None:
        if self._exchange is not None and self._connection and not self._connection.is_closed:
            return self._exchange
        if time.monotonic() < self._retry_after:
            return None
        async with self._lock:
            if self._exchange is not None and self._connection and not self._connection.is_closed:
                return self._exchange
            try:
                self._connection = await aio_pika.connect_robust(RABBITMQ_URL, timeout=3)
                channel = await self._connection.channel()
                # vsaka storitev sama deklarira exchange, queue in binding (enake nastavitve povsod)
                self._exchange = await channel.declare_exchange(
                    EXCHANGE, aio_pika.ExchangeType.DIRECT, durable=True)
                queue = await channel.declare_queue(QUEUE, durable=True)
                await queue.bind(self._exchange, ROUTING_KEY)
                return self._exchange
            except Exception as err:  # noqa: BLE001 - RabbitMQ ne sme podreti storitve
                self._exchange = None
                self._retry_after = time.monotonic() + RETRY_SECONDS
                _console.warning(f"RabbitMQ ni dosegljiv ({err}), logi samo v konzolo")
                return None

    async def start(self) -> None:
        await self._ensure()

    async def _publish(self, entry: dict) -> None:
        exchange = await self._ensure()
        if exchange is None:
            return
        try:
            await exchange.publish(
                aio_pika.Message(
                    body=json.dumps(entry, ensure_ascii=False).encode(),
                    content_type="application/json",
                    delivery_mode=aio_pika.DeliveryMode.PERSISTENT,
                ),
                routing_key=ROUTING_KEY,
            )
        except Exception as err:  # noqa: BLE001
            _console.warning(f"Pošiljanje loga v RabbitMQ ni uspelo: {err}")

    def publish(self, entry: dict) -> None:
        """Pošlje log v ozadju, da zahtevek ne čaka na RabbitMQ."""
        task = asyncio.create_task(self._publish(entry))
        self._tasks.add(task)
        task.add_done_callback(self._tasks.discard)

    async def close(self) -> None:
        if self._tasks:
            await asyncio.gather(*self._tasks, return_exceptions=True)
        if self._connection is not None:
            await self._connection.close()


publisher = LogPublisher()


def _user_id(request: Request) -> str | None:
    """ID uporabnika iz JWT (samo za log, brez preverjanja - to naredijo klici sami)."""
    auth = request.headers.get("authorization", "")
    if not auth.lower().startswith("bearer "):
        return None
    try:
        return str(jwt.decode(auth[7:], options={"verify_signature": False}).get("sub"))
    except jwt.InvalidTokenError:
        return None


def _level(status: int) -> str:
    if status >= 500:
        return "ERROR"
    if status >= 400:
        return "WARN"
    return "INFO"


def _log(entry: dict) -> None:
    ts = datetime.fromisoformat(entry["timestamp"].replace("Z", "+00:00"))
    console_ts = ts.strftime("%Y-%m-%d %H:%M:%S,") + f"{ts.microsecond // 1000:03d}"
    _console.info(f"{console_ts} {entry['level']} {entry['url']} Correlation: {entry['correlationId']} "
                  f"[{entry['service']}] - <* {entry['message']} *>")
    publisher.publish(entry)


def setup(app: FastAPI, service_name: str) -> None:
    """Doda middleware, ki za vsak zahtevek nastavi correlation ID in zapiše log."""

    @app.middleware("http")
    async def log_requests(request: Request, call_next):
        cid = request.headers.get(HEADER) or str(uuid.uuid4())
        token = correlation_id.set(cid)
        start = time.perf_counter()
        status, error = 500, None
        try:
            response = await call_next(request)
            status = response.status_code
            response.headers[HEADER] = cid
            return response
        except Exception as err:
            error = f"{type(err).__name__}: {err}"
            raise
        finally:
            correlation_id.reset(token)
            if not request.url.path.startswith(_SKIP_PATHS):
                entry = {
                    "timestamp": datetime.now(timezone.utc).isoformat(timespec="milliseconds")
                                 .replace("+00:00", "Z"),
                    "level": _level(status),
                    "service": service_name,
                    "method": request.method,
                    "url": str(request.url),
                    "correlationId": cid,
                    "message": f"Klic storitve {request.method} {request.url.path}",
                    "status": status,
                    "durationMs": round((time.perf_counter() - start) * 1000),
                }
                user_id = _user_id(request)
                if user_id:
                    entry["userId"] = user_id
                if error:
                    entry["error"] = error
                _log(entry)


def add_correlation_header(request) -> None:
    """httpx event hook: pri vsakem klicu druge storitve doda X-Correlation-ID."""
    cid = correlation_id.get()
    if cid != "-":
        request.headers[HEADER] = cid
