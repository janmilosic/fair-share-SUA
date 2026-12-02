from datetime import datetime, timezone

from fastapi import APIRouter, Depends, HTTPException, Query, Response, status
from sqlalchemy import delete, select
from sqlalchemy.orm import Session

from . import clients, config
from .database import get_db
from .models import RevokedToken, User
from .schemas import (
    ErrorResponse,
    LoginRequest,
    PasswordChange,
    TokenResponse,
    UserCreate,
    UserOut,
    UserUpdate,
)
from .security import (
    create_token,
    get_token_payload,
    hash_password,
    require_self,
    verify_password,
)

users = APIRouter(prefix="/users", tags=["Uporabniki"])
auth = APIRouter(prefix="/auth", tags=["Prijava"])

_404 = {404: {"model": ErrorResponse, "description": "Uporabnik ne obstaja"}}
_401 = {401: {"model": ErrorResponse, "description": "Manjka, neveljaven ali preklican žeton"}}
_AUTH = {401: {"model": ErrorResponse, "description": "Manjka ali neveljaven žeton"},
         403: {"model": ErrorResponse, "description": "Ni lasten račun"}}


def _get_user_or_404(db: Session, user_id: int) -> User:
    user = db.get(User, user_id)
    if user is None:
        raise HTTPException(status.HTTP_404_NOT_FOUND, f"Uporabnik {user_id} ne obstaja")
    return user


def _email_taken(db: Session, email: str, exclude_id: int | None = None) -> bool:
    query = select(User.id).where(User.email == email.lower())
    if exclude_id is not None:
        query = query.where(User.id != exclude_id)
    return db.scalar(query) is not None


# ---------------- GET ----------------

@users.get("/{user_id}", response_model=UserOut, responses={**_404, **_401},
           summary="Profil uporabnika (kliče ga Group Service za preverjanje uporabnika)")
def get_user(user_id: int, db: Session = Depends(get_db), _: dict = Depends(get_token_payload)):
    return _get_user_or_404(db, user_id)


@users.get("", response_model=list[UserOut], responses=_401, summary="Iskanje uporabnikov po e-pošti (za povabila)")
def search_users(
    email: str | None = Query(default=None, description="Točen e-naslov; brez parametra vrne vse"),
    limit: int = Query(default=50, ge=1, le=200),
    db: Session = Depends(get_db),
    _: dict = Depends(get_token_payload),
):
    query = select(User).order_by(User.id).limit(limit)
    if email:
        query = query.where(User.email == email.strip().lower())
    return db.scalars(query).all()


# ---------------- POST ----------------

@users.post("", response_model=UserOut, status_code=status.HTTP_201_CREATED,
            responses={409: {"model": ErrorResponse, "description": "E-naslov je že v uporabi"}},
            summary="Registracija")
def register(data: UserCreate, db: Session = Depends(get_db)):
    if _email_taken(db, data.email):
        raise HTTPException(status.HTTP_409_CONFLICT, "E-naslov je že v uporabi")
    user = User(name=data.name.strip(), email=data.email.lower(), password_hash=hash_password(data.password))
    db.add(user)
    db.commit()
    return user


@auth.post("/login", response_model=TokenResponse,
           responses={401: {"model": ErrorResponse, "description": "Napačen e-naslov ali geslo"}},
           summary="Prijava - vrne JWT žeton")
def login(data: LoginRequest, db: Session = Depends(get_db)):
    user = db.scalar(select(User).where(User.email == data.email.lower()))
    if user is None or not verify_password(data.password, user.password_hash):
        raise HTTPException(status.HTTP_401_UNAUTHORIZED, "Napačen e-naslov ali geslo")
    return TokenResponse(
        access_token=create_token(user.id, user.email, user.name),
        expires_in=config.JWT_EXPIRE_MINUTES * 60,
        user=UserOut.model_validate(user),
    )


# ---------------- PUT ----------------

@users.put("/{user_id}", response_model=UserOut,
           responses={**_404, **_AUTH, 409: {"model": ErrorResponse, "description": "E-naslov je že v uporabi"}},
           summary="Urejanje profila (ime, e-pošta)")
def update_user(user_id: int, data: UserUpdate, db: Session = Depends(get_db),
                payload: dict = Depends(get_token_payload)):
    require_self(user_id, payload)
    user = _get_user_or_404(db, user_id)
    if data.email is not None:
        if _email_taken(db, data.email, exclude_id=user_id):
            raise HTTPException(status.HTTP_409_CONFLICT, "E-naslov je že v uporabi")
        user.email = data.email.lower()
    if data.name is not None:
        user.name = data.name.strip()
    db.commit()
    return user


@users.put("/{user_id}/password", status_code=status.HTTP_204_NO_CONTENT,
           responses={**_404, **_AUTH, 400: {"model": ErrorResponse, "description": "Napačno staro geslo"}},
           summary="Sprememba gesla")
def change_password(user_id: int, data: PasswordChange, db: Session = Depends(get_db),
                    payload: dict = Depends(get_token_payload)):
    require_self(user_id, payload)
    user = _get_user_or_404(db, user_id)
    if not verify_password(data.old_password, user.password_hash):
        raise HTTPException(status.HTTP_400_BAD_REQUEST, "Napačno staro geslo")
    user.password_hash = hash_password(data.new_password)
    db.commit()
    return Response(status_code=status.HTTP_204_NO_CONTENT)


# ---------------- DELETE ----------------

@users.delete("/{user_id}", status_code=status.HTTP_204_NO_CONTENT,
              responses={**_404, **_AUTH,
                         409: {"model": ErrorResponse, "description": "Uporabnik ima neporavnane dolgove"},
                         503: {"model": ErrorResponse, "description": "Group/Balance Service ni dosegljiv"}},
              summary="Izbris računa (prej preveri dolgove pri Balance Service)")
def delete_user(user_id: int, db: Session = Depends(get_db), payload: dict = Depends(get_token_payload)):
    require_self(user_id, payload)
    user = _get_user_or_404(db, user_id)
    if config.BALANCE_SERVICE_ENABLED:
        group_id = clients.find_unsettled_group(user_id, payload["token"])
        if group_id is not None:
            raise HTTPException(status.HTTP_409_CONFLICT,
                                f"Uporabnik ima neporavnane dolgove v skupini {group_id}")
    clients.leave_all_groups(user_id, payload["token"])
    db.delete(user)
    _revoke(db, payload)
    db.commit()
    return Response(status_code=status.HTTP_204_NO_CONTENT)


@auth.delete("/session", status_code=status.HTTP_204_NO_CONTENT, responses=_AUTH,
             summary="Odjava - prekliče trenutni žeton")
def logout(db: Session = Depends(get_db), payload: dict = Depends(get_token_payload)):
    # sproti počistimo že potekle preklicane žetone, da tabela ne raste
    db.execute(delete(RevokedToken).where(RevokedToken.expires_at < datetime.now(timezone.utc)))
    _revoke(db, payload)
    db.commit()
    return Response(status_code=status.HTTP_204_NO_CONTENT)


def _revoke(db: Session, payload: dict) -> None:
    db.add(RevokedToken(jti=payload["jti"], expires_at=datetime.fromtimestamp(payload["exp"], timezone.utc)))
