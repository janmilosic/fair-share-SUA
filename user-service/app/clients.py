"""Klici na druge storitve: Group Service (Simeon) in Balance Service (Liljana).

En skupen httpx.Client -> povezave se ponovno uporabijo; kratki timeouti, da ne čakamo,
če druga storitev ne deluje. Uporabnikov JWT žeton se posreduje naprej v glavi Authorization.
"""
import httpx
from fastapi import HTTPException, status

from . import config
from .logs import add_correlation_header

http = httpx.Client(timeout=httpx.Timeout(3.0, connect=2.0),
                    event_hooks={"request": [add_correlation_header]})

# razlika manjša od pol centa se šteje kot poravnano
_EPSILON = 0.005


def _auth(token: str) -> dict:
    return {"Authorization": f"Bearer {token}"}


def _unavailable(service: str, err: Exception) -> HTTPException:
    return HTTPException(status.HTTP_503_SERVICE_UNAVAILABLE, f"{service} ni dosegljiv: {err}")


def get_user_groups(token: str) -> list[dict]:
    """GET /groups na Group Service - skupine prijavljenega uporabnika (iz žetona)."""
    try:
        r = http.get(f"{config.GROUP_SERVICE_URL}/groups", headers=_auth(token))
        r.raise_for_status()
        return r.json()
    except httpx.HTTPError as err:
        raise _unavailable("Group Service", err)


def find_unsettled_group(user_id: int, token: str) -> int | None:
    """Vrne ID prve skupine, v kateri ima uporabnik neporavnan dolg/terjatev, ali None.

    Za vsako skupino uporabnika pokliče GET /balances/{groupId} na Balance Service.
    """
    for group in get_user_groups(token):
        group_id = group["id"]
        try:
            r = http.get(f"{config.BALANCE_SERVICE_URL}/balances/{group_id}", headers=_auth(token))
            if r.status_code == status.HTTP_404_NOT_FOUND:
                continue  # skupina še nima stroškov
            r.raise_for_status()
            body = r.json()
        except httpx.HTTPError as err:
            raise _unavailable("Balance Service", err)
        for entry in body.get("balances", []):
            if str(entry.get("userId")) == str(user_id) and abs(float(entry.get("balance", 0))) > _EPSILON:
                return group_id
    return None


def leave_all_groups(user_id: int, token: str) -> None:
    """Po izbrisu računa odstrani uporabnika iz vseh skupin. Napake se ignorirajo (best effort)."""
    try:
        for group in get_user_groups(token):
            http.delete(f"{config.GROUP_SERVICE_URL}/groups/{group['id']}/members/{user_id}",
                        headers=_auth(token))
    except (HTTPException, httpx.HTTPError):
        pass
