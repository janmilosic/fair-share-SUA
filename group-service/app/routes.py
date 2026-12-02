import secrets

from fastapi import APIRouter, Depends, HTTPException, Query, Response, status
from sqlalchemy import func, select
from sqlalchemy.orm import Session

from . import clients
from .database import get_db
from .models import Group, Member
from .security import get_current_user
from .schemas import ErrorResponse, GroupCreate, GroupOut, GroupUpdate, JoinRequest, MemberOut

# vsi klici zahtevajo veljaven JWT žeton
router = APIRouter(
    prefix="/groups", tags=["Skupine"], dependencies=[Depends(get_current_user)],
    responses={401: {"model": ErrorResponse, "description": "Manjka, neveljaven ali potekel žeton"}},
)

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


# ---------------- POST ----------------

@router.post("", response_model=GroupOut, status_code=status.HTTP_201_CREATED,
             responses={404: {"model": ErrorResponse, "description": "Uporabnik ne obstaja"}, **_503},
             summary="Nova skupina (preveri uporabnika pri User Service)")
def create_group(data: GroupCreate, db: Session = Depends(get_db)):
    clients.ensure_user_exists(data.owner_id)
    group = Group(name=data.name.strip(), type=data.type.strip().lower(),
                  invite_code=_new_invite_code(db), owner_id=data.owner_id)
    group.members.append(Member(user_id=data.owner_id, role="owner"))
    db.add(group)
    db.commit()
    return _out(group, 1)


@router.post("/join", response_model=GroupOut,
             responses={404: {"model": ErrorResponse, "description": "Napačna koda ali uporabnik ne obstaja"},
                        409: {"model": ErrorResponse, "description": "Uporabnik je že član"}, **_503},
             summary="Pridružitev skupini s kodo povabila")
def join_group(data: JoinRequest, db: Session = Depends(get_db)):
    group = db.scalar(select(Group).where(Group.invite_code == data.invite_code.strip().upper()))
    if group is None:
        raise HTTPException(status.HTTP_404_NOT_FOUND, "Napačna koda povabila")
    if db.get(Member, (group.id, data.user_id)) is not None:
        raise HTTPException(status.HTTP_409_CONFLICT, "Uporabnik je že član skupine")
    clients.ensure_user_exists(data.user_id)
    db.add(Member(group_id=group.id, user_id=data.user_id, role="member"))
    db.commit()
    return _group_out(db, group.id)


# ---------------- GET ----------------

@router.get("", response_model=list[GroupOut], summary="Skupine uporabnika")
def list_groups(
    user_id: int | None = Query(default=None, alias="userId", description="Brez parametra vrne vse skupine"),
    db: Session = Depends(get_db),
):
    query = select(Group, _member_count).order_by(Group.id)
    if user_id is not None:
        query = query.join(Member).where(Member.user_id == user_id)
    return [_out(group, count) for group, count in db.execute(query)]


@router.get("/{group_id}", response_model=GroupOut, responses=_404, summary="Podatki o skupini")
def get_group(group_id: int, db: Session = Depends(get_db)):
    return _group_out(db, group_id)


@router.get("/{group_id}/members", response_model=list[MemberOut], responses=_404,
            summary="Člani skupine (kličejo ga Expense, Balance in List Service)")
def get_members(group_id: int, db: Session = Depends(get_db)):
    group = _get_group_or_404(db, group_id)
    return group.members


# ---------------- PUT ----------------

@router.put("/{group_id}", response_model=GroupOut, responses=_404, summary="Urejanje imena in tipa skupine")
def update_group(group_id: int, data: GroupUpdate, db: Session = Depends(get_db)):
    group = _get_group_or_404(db, group_id)
    if data.name is not None:
        group.name = data.name.strip()
    if data.type is not None:
        group.type = data.type.strip().lower()
    db.commit()
    return _group_out(db, group_id)


@router.put("/{group_id}/invite-code", response_model=GroupOut, responses=_404,
            summary="Nova koda povabila (stara ne velja več)")
def regenerate_invite_code(group_id: int, db: Session = Depends(get_db)):
    group = _get_group_or_404(db, group_id)
    group.invite_code = _new_invite_code(db)
    db.commit()
    return _group_out(db, group_id)


# ---------------- DELETE ----------------

@router.delete("/{group_id}", status_code=status.HTTP_204_NO_CONTENT, responses={**_404, **_503},
               summary="Izbris skupine (izbriše tudi sezname pri List Service)")
def delete_group(group_id: int, db: Session = Depends(get_db)):
    group = _get_group_or_404(db, group_id)
    clients.delete_group_lists(group_id)  # najprej List Service; če ne uspe, skupina ostane
    db.delete(group)
    db.commit()
    return Response(status_code=status.HTTP_204_NO_CONTENT)


@router.delete("/{group_id}/members/{user_id}", status_code=status.HTTP_204_NO_CONTENT,
               responses={404: {"model": ErrorResponse, "description": "Skupina ali član ne obstaja"}, **_503},
               summary="Izstop ali odstranitev člana")
def remove_member(group_id: int, user_id: int, db: Session = Depends(get_db)):
    group = _get_group_or_404(db, group_id)
    member = db.get(Member, (group_id, user_id))
    if member is None:
        raise HTTPException(status.HTTP_404_NOT_FOUND, f"Uporabnik {user_id} ni član skupine {group_id}")

    remaining = [m for m in group.members if m.user_id != user_id]
    if not remaining:
        # zadnji član odide -> skupina se izbriše skupaj s seznami
        clients.delete_group_lists(group_id)
        db.delete(group)
    else:
        group.members.remove(member)
        if group.owner_id == user_id:
            # lastnik odide -> lastništvo dobi najdlje prisoten član
            new_owner = remaining[0]
            new_owner.role = "owner"
            group.owner_id = new_owner.user_id
    db.commit()
    return Response(status_code=status.HTTP_204_NO_CONTENT)
