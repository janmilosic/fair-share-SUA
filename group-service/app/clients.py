"""Klici na druge storitve: User Service (Simeon) in List Service (Jan).

En skupen httpx.Client -> povezave se ponovno uporabijo; kratki timeouti, da ne čakamo,
če druga storitev ne deluje.
"""
import httpx
from fastapi import HTTPException, status

from . import config

http = httpx.Client(timeout=httpx.Timeout(3.0, connect=2.0))


def ensure_user_exists(user_id: int) -> None:
    """GET /users/{id} na User Service. 404 -> uporabnik ne obstaja, druge napake -> 503."""
    if not config.USER_SERVICE_ENABLED:
        return
    try:
        r = http.get(f"{config.USER_SERVICE_URL}/users/{user_id}")
    except httpx.HTTPError as err:
        raise HTTPException(status.HTTP_503_SERVICE_UNAVAILABLE, f"User Service ni dosegljiv: {err}")
    if r.status_code == status.HTTP_404_NOT_FOUND:
        raise HTTPException(status.HTTP_404_NOT_FOUND, f"Uporabnik {user_id} ne obstaja")
    if r.is_error:
        raise HTTPException(status.HTTP_503_SERVICE_UNAVAILABLE, f"User Service je vrnil napako {r.status_code}")


def delete_group_lists(group_id: int) -> None:
    """DELETE /groups/{groupId}/lists na List Service - izbriše vse sezname skupine."""
    if not config.LIST_SERVICE_ENABLED:
        return
    try:
        r = http.delete(f"{config.LIST_SERVICE_URL}/groups/{group_id}/lists")
    except httpx.HTTPError as err:
        raise HTTPException(status.HTTP_503_SERVICE_UNAVAILABLE, f"List Service ni dosegljiv: {err}")
    # 404 = skupina nima seznamov, kar je v redu
    if r.is_error and r.status_code != status.HTTP_404_NOT_FOUND:
        raise HTTPException(status.HTTP_503_SERVICE_UNAVAILABLE, f"List Service je vrnil napako {r.status_code}")
