"""Zgoščevanje gesel (bcrypt) in JWT žetoni."""
import uuid
from datetime import datetime, timedelta, timezone

import bcrypt
import jwt
from fastapi import Depends, HTTPException, status
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer
from sqlalchemy.orm import Session

from . import config
from .database import get_db
from .models import RevokedToken

_bearer = HTTPBearer(auto_error=False)


def _pw_bytes(password: str) -> bytes:
    # bcrypt upošteva največ 72 bajtov (šumniki so po 2 bajta)
    return password.encode()[:72]


def hash_password(password: str) -> str:
    return bcrypt.hashpw(_pw_bytes(password), bcrypt.gensalt()).decode()


def verify_password(password: str, password_hash: str) -> bool:
    return bcrypt.checkpw(_pw_bytes(password), password_hash.encode())


def create_token(user_id: int, email: str, name: str) -> str:
    """JWT, ki ga lahko z istim JWT_SECRET preverijo tudi ostale storitve (sub = ID uporabnika)."""
    now = datetime.now(timezone.utc)
    payload = {
        "sub": str(user_id),
        "email": email,
        "name": name,
        "jti": uuid.uuid4().hex,
        "iat": now,
        "exp": now + timedelta(minutes=config.JWT_EXPIRE_MINUTES),
    }
    return jwt.encode(payload, config.JWT_SECRET, algorithm=config.JWT_ALGORITHM)


def get_token_payload(
    credentials: HTTPAuthorizationCredentials | None = Depends(_bearer),
    db: Session = Depends(get_db),
) -> dict:
    """Odvisnost za zaščitene klice: preveri žeton in da ni bil preklican z odjavo."""
    if credentials is None:
        raise HTTPException(status.HTTP_401_UNAUTHORIZED, "Manjka žeton (Authorization: Bearer ...)")
    try:
        payload = jwt.decode(credentials.credentials, config.JWT_SECRET, algorithms=[config.JWT_ALGORITHM])
    except jwt.ExpiredSignatureError:
        raise HTTPException(status.HTTP_401_UNAUTHORIZED, "Žeton je potekel")
    except jwt.InvalidTokenError:
        raise HTTPException(status.HTTP_401_UNAUTHORIZED, "Neveljaven žeton")
    if db.get(RevokedToken, payload.get("jti")) is not None:
        raise HTTPException(status.HTTP_401_UNAUTHORIZED, "Žeton je bil preklican (odjava)")
    payload["token"] = credentials.credentials  # surov žeton za posredovanje drugim storitvam
    return payload


def require_self(user_id: int, payload: dict) -> None:
    """Uporabnik lahko ureja/briše samo svoj račun."""
    if payload.get("sub") != str(user_id):
        raise HTTPException(status.HTTP_403_FORBIDDEN, "Dovoljeno samo za lasten račun")
