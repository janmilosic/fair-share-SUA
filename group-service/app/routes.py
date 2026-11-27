import secrets

from fastapi import APIRouter, Depends, HTTPException, Query, Response, status
from sqlalchemy import func, select
from sqlalchemy.orm import Session

from . import clients
from .database import get_db
from .models import Group, Member
from .schemas import ErrorResponse, GroupCreate, GroupOut, GroupUpdate, JoinRequest, MemberOut

router = APIRouter(prefix="/groups", tags=["Skupine"])

_404 = {404: {"model": ErrorResponse, "description": "Skupina ne obstaja"}}
_503 = {503: {"model": ErrorResponse, "description": "Druga storitev ni dosegljiva"}}

# brez znakov, ki jih je lahko zamešati (0/O, 1/I)
_CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

# število članov kot podpoizvedba -> ena poizvedba namesto ene na skupino
_member_count = (
    select(func.count()).where(Member.group_id == Group.id).correlate(Group).scalar_subquery()
)


def _new_invite_code(db: Session) -> str:
    while True:
        code = "".join(secrets.choice(_CODE_ALPHABET) for _ in range(8))
        if db.scalar(select(Group.id).where(Group.invite_code == code)) is None:
            return code


def _out(group: Group, member_count: int) -> GroupOut:
    return GroupOut(
        id=group.id, name=group.name, type=group.type, invite_code=group.invite_code,
        owner_id=group.owner_id, member_count=member_count, created_at=group.created_at,
    )


def _get_group_or_404(db: Session, group_id: int) -> Group:
    group = db.get(Group, group_id)
    if group is None:
        raise HTTPException(status.HTTP_404_NOT_FOUND, f"Skupina {group_id} ne obstaja")
    return group


def _group_out(db: Session, group_id: int) -> GroupOut:
    row = db.execute(select(Group, _member_count).where(Group.id == group_id)).first()
    if row is None:
        raise HTTPException(status.HTTP_404_NOT_FOUND, f"Skupina {group_id} ne obstaja")
    return _out(*row)
