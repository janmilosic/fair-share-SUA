"""Preverjanje JWT žetona, ki ga izda User Service ob prijavi.

Žeton se preveri lokalno s skupnim JWT_SECRET (podpis + čas poteka), brez klica User Service.
"""
from dataclasses import dataclass

import jwt
from fastapi import Depends, HTTPException, status
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer

from . import config

_bearer = HTTPBearer(auto_error=False)


@dataclass
class CurrentUser:
    id: int
    name: str
    token: str  # surov žeton, ki ga posredujemo naprej drugim storitvam


def _unauthorized(message: str) -> HTTPException:
    return HTTPException(status.HTTP_401_UNAUTHORIZED, message, headers={"WWW-Authenticate": "Bearer"})


def get_current_user(credentials: HTTPAuthorizationCredentials | None = Depends(_bearer)) -> CurrentUser:
    """Odvisnost za vse klice: preveri glavo Authorization: Bearer <žeton>."""
    if credentials is None:
        raise _unauthorized("Manjka žeton (Authorization: Bearer ...)")
    try:
        payload = jwt.decode(
            credentials.credentials, config.JWT_SECRET, algorithms=[config.JWT_ALGORITHM],
            options={"require": ["sub", "exp"]},
        )
        user_id = int(payload["sub"])
    except jwt.ExpiredSignatureError:
        raise _unauthorized("Žeton je potekel")
    except (jwt.InvalidTokenError, ValueError):
        raise _unauthorized("Neveljaven žeton")
    return CurrentUser(id=user_id, name=payload.get("name", ""), token=credentials.credentials)
