"""Nastavitve storitve - vse se bere iz okoljskih spremenljivk (docker-compose / .env)."""
import os


def _bool(name: str, default: bool) -> bool:
    return os.getenv(name, str(default)).strip().lower() in ("1", "true", "yes")


def _database_url() -> str:
    # DATABASE_URL ima prednost (npr. sqlite za teste), sicer se sestavi iz DB_* spremenljivk
    if os.getenv("DATABASE_URL"):
        return os.environ["DATABASE_URL"]
    host = os.getenv("DB_HOST", "localhost")
    port = os.getenv("DB_PORT", "5432")
    name = os.getenv("DB_NAME", "users")
    user = os.getenv("DB_USER", "fairshare")
    password = os.getenv("DB_PASSWORD", "fairshare_dev")
    return f"postgresql+psycopg://{user}:{password}@{host}:{port}/{name}"


DATABASE_URL = _database_url()

JWT_SECRET = os.getenv("JWT_SECRET", "nakljucen-niz-za-skrivnost")
JWT_ALGORITHM = "HS256"
JWT_EXPIRE_MINUTES = int(os.getenv("JWT_EXPIRE_MINUTES", "60"))

GROUP_SERVICE_URL = os.getenv("GROUP_SERVICE_URL", "http://group-service:8080")
BALANCE_SERVICE_URL = os.getenv("BALANCE_SERVICE_URL", "http://balance-service:8080")
# false = pred izbrisom računa ne preverjaj dolgov (dokler Balance Service ne teče)
BALANCE_SERVICE_ENABLED = _bool("BALANCE_SERVICE_ENABLED", False)
