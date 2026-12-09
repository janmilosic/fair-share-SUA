# Logiranje (Messaging & Logging)

Skupna pravila za vse storitve, da so logi enotni in sledljivi.

## RabbitMQ

| Nastavitev | Vrednost |
|---|---|
| Naslov (znotraj Dockerja) | `amqp://${RABBITMQ_USER}:${RABBITMQ_PASSWORD}@rabbitmq:5672` |
| Upravljalna konzola | http://localhost:15672 (uporabnik in geslo iz `.env`) |
| Exchange | `fairshare-logs`, tip `direct`, `durable: true` |
| Queue | `fairshare-logs-queue`, `durable: true` |
| Routing key | `logs` |

- Vsaka storitev ob zagonu **sama deklarira** exchange, queue in binding (z zgornjimi nastavitvami),
  da se logi ne izgubijo, tudi če Logging Service še ne teče.
- Sporočila se pošiljajo kot **persistent** (`deliveryMode: 2`) s `contentType: application/json`.
- Če RabbitMQ ni dosegljiv, storitev **normalno deluje naprej** in log samo izpiše v konzolo.
- Uporabnik in geslo sta v `.env` (`RABBITMQ_USER`, `RABBITMQ_PASSWORD`), nikoli v kodi.
- V `docker-compose.yml` vsak svoji storitvi doda
  `RABBITMQ_URL: amqp://${RABBITMQ_USER}:${RABBITMQ_PASSWORD}@rabbitmq:5672`
  in `depends_on: rabbitmq: condition: service_healthy`.

## Correlation ID

- Glava: **`X-Correlation-ID`**
- Če zahtevek glavo že ima, storitev uporabi to vrednost. Če je nima, ustvari nov UUID.
- Storitev ID **posreduje pri vseh klicih drugih storitev** (enako kot `Authorization`) in ga vrne
  v glavi odgovora.
- Tako imajo vsi logi enega uporabnikovega dejanja (npr. List → Expense → Group) isti ID.

## Sporočilo v RabbitMQ (JSON)

Ena vrstica = en log. Obvezna polja:

    {
      "timestamp": "2026-12-09T14:03:11.123Z",
      "level": "INFO",
      "service": "group-service",
      "method": "GET",
      "url": "http://localhost:8002/groups/1/members",
      "correlationId": "3f2a9c1e-7b4d-4e2a-9f10-2c5d8e6a1b77",
      "message": "Klic storitve GET /groups/1/members"
    }

Neobvezna polja: `status` (HTTP koda), `durationMs`, `userId` (iz JWT `sub`), `error`.

- `timestamp`: ISO 8601 v **UTC** (`...Z`), da Logging Service filtrira po datumu brez parsanja besedila
- `level`: `INFO`, `WARN` ali `ERROR`
  - `INFO`: uspešen zahtevek (2xx, 3xx)
  - `WARN`: napaka odjemalca (4xx)
  - `ERROR`: napaka storitve (5xx) ali izjema
- `service`: ime storitve, enako kot v `docker-compose.yml` (`user-service`, `group-service`,
  `expense-service`, `balance-service`, `list-service`)

## Izpis v konzolo

Isti log se izpiše v konzolo v obliki iz navodil:

    <timestamp> <LEVEL> <URL> Correlation: <correlationId> [<service>] - <* <sporočilo> *>

Primer:

    2026-12-09 14:03:11,123 INFO http://localhost:8002/groups/1/members Correlation: 3f2a9c1e-7b4d-4e2a-9f10-2c5d8e6a1b77 [group-service] - <* Klic storitve GET /groups/1/members *>

## Logging Service

- `POST /logs`: prenese vse loge iz `fairshare-logs-queue` v svojo bazo
- `GET /logs/{datumOd}/{datumDo}`: logi med dvema datumoma (po polju `timestamp`)
- `DELETE /logs`: izbriše vse shranjene loge (zaščiten z `LOGS_ADMIN_KEY` iz `.env`)

## Sporočilo v RabbitMQ (JSON)

Ena vrstica = en log. Obvezna polja:

    {
      "timestamp": "2026-12-09T14:03:11.123Z",
      "level": "INFO",
      "service": "group-service",
      "method": "GET",
      "url": "http://localhost:8002/groups/1/members",
      "correlationId": "3f2a9c1e-7b4d-4e2a-9f10-2c5d8e6a1b77",
      "message": "Klic storitve GET /groups/1/members"
    }

Neobvezna polja: `status` (HTTP koda), `durationMs`, `userId` (iz JWT `sub`), `error`.

- `timestamp`: ISO 8601 v **UTC** (`...Z`), da Logging Service filtrira po datumu brez parsanja besedila
- `level`: `INFO`, `WARN` ali `ERROR`
  - `INFO`: uspešen zahtevek (2xx, 3xx)
  - `WARN`: napaka odjemalca (4xx)
  - `ERROR`: napaka storitve (5xx) ali izjema
- `service`: ime storitve, enako kot v `docker-compose.yml` (`user-service`, `group-service`,
  `expense-service`, `balance-service`, `list-service`)

## Izpis v konzolo

Isti log se izpiše v konzolo v obliki iz navodil:

    <timestamp> <LEVEL> <URL> Correlation: <correlationId> [<service>] - <* <sporočilo> *>

Primer:

    2026-12-09 14:03:11,123 INFO http://localhost:8002/groups/1/members Correlation: 3f2a9c1e-7b4d-4e2a-9f10-2c5d8e6a1b77 [group-service] - <* Klic storitve GET /groups/1/members *>

## Logging Service

- `POST /logs`: prenese vse loge iz `fairshare-logs-queue` v svojo bazo
- `GET /logs/{datumOd}/{datumDo}`: logi med dvema datumoma (po polju `timestamp`)
- `DELETE /logs`: izbriše vse shranjene loge (zaščiten z `LOGS_ADMIN_KEY` iz `.env`)
