"""Povezava z bazo. En engine z majhnim bazenom povezav za celo storitev."""
from sqlalchemy import create_engine
from sqlalchemy.orm import DeclarativeBase, sessionmaker

from .config import DATABASE_URL

_kwargs = {"pool_pre_ping": True}
if DATABASE_URL.startswith("sqlite"):
    _kwargs["connect_args"] = {"check_same_thread": False}
else:
    # majhen bazen povezav -> manj porabe virov
    _kwargs.update(pool_size=5, max_overflow=5)

engine = create_engine(DATABASE_URL, **_kwargs)
SessionLocal = sessionmaker(bind=engine, autoflush=False, expire_on_commit=False)


class Base(DeclarativeBase):
    pass


def get_db():
    """FastAPI odvisnost: ena seja na zahtevek, ki se po koncu vedno zapre."""
    db = SessionLocal()
    try:
        yield db
    finally:
        db.close()
