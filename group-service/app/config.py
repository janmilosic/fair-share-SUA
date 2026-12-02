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
    name = os.getenv("DB_NAME", "groups")
    user = os.getenv("DB_USER", "fairshare")
    password = os.getenv("DB_PASSWORD", "fairshare_dev")
    return f"postgresql+psycopg://{user}:{password}@{host}:{port}/{name}"


DATABASE_URL = _database_url()

USER_SERVICE_URL = os.getenv("USER_SERVICE_URL", "http://user-service:8080")
# false = ne preverjaj, ali uporabnik obstaja (npr. za samostojno testiranje)
USER_SERVICE_ENABLED = _bool("USER_SERVICE_ENABLED", True)

LIST_SERVICE_URL = os.getenv("LIST_SERVICE_URL", "http://list-service:8005")
# false = ob izbrisu skupine ne kliči List Service (dokler Jan ne doda DELETE /groups/{id}/lists)
LIST_SERVICE_ENABLED = _bool("LIST_SERVICE_ENABLED", False)

# skupna skrivnost za preverjanje JWT (enaka kot v User Service)
JWT_SECRET = os.getenv("JWT_SECRET", "nakljucen-niz-za-skrivnost")
JWT_ALGORITHM = "HS256"
