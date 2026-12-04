"""Oblike zahtevkov in odgovorov. JSON uporablja camelCase (kot ostale storitve v projektu)."""
from datetime import datetime

from pydantic import BaseModel, ConfigDict, Field
from pydantic.alias_generators import to_camel


class Schema(BaseModel):
    model_config = ConfigDict(alias_generator=to_camel, populate_by_name=True, from_attributes=True)


class GroupCreate(Schema):
    """Lastnik skupine je prijavljeni uporabnik (iz JWT žetona)."""

    name: str = Field(min_length=1, max_length=100, examples=["Stanovanje"])
    type: str = Field(default="drugo", min_length=1, max_length=30,
                      description="npr. stanovanje, potovanje, zabava, drugo", examples=["stanovanje"])


class GroupUpdate(Schema):
    name: str | None = Field(default=None, min_length=1, max_length=100)
    type: str | None = Field(default=None, min_length=1, max_length=30)


class JoinRequest(Schema):
    """Pridruži se prijavljeni uporabnik (iz JWT žetona)."""

    invite_code: str = Field(min_length=1, max_length=12, examples=["K7M2QX9A"])


class GroupOut(Schema):
    id: int
    name: str
    type: str
    invite_code: str
    owner_id: int
    member_count: int
    created_at: datetime


class MemberOut(Schema):
    user_id: int
    role: str
    joined_at: datetime


class ErrorResponse(Schema):
    detail: str
