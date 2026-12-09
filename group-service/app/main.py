"""FairShare - Group Service (Python + FastAPI).

OpenAPI: /openapi.json, Swagger UI: /docs
"""
from contextlib import asynccontextmanager

from fastapi import Depends, FastAPI
from sqlalchemy import text
from sqlalchemy.orm import Session

from . import clients, logs
from .database import Base, engine, get_db
from .routes import router


@asynccontextmanager
async def lifespan(app: FastAPI):
    Base.metadata.create_all(engine)  # tabele se ustvarijo ob zagonu
    await logs.publisher.start()  # deklarira exchange, queue in binding
    yield
    await logs.publisher.close()
    clients.http.close()
    engine.dispose()


app = FastAPI(
    title="FairShare Group Service",
    description="Skupine, člani in kode povabil.",
    version="1.0.0",
    lifespan=lifespan,
)
logs.setup(app, "group-service")
app.include_router(router)


@app.get("/health", tags=["Health"], summary="Ali storitev in baza delujeta")
def health(db: Session = Depends(get_db)):
    db.execute(text("SELECT 1"))
    return {"status": "ok"}
