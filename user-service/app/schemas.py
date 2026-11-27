"""Oblike zahtevkov in odgovorov. JSON uporablja camelCase (kot ostale storitve v projektu)."""
from datetime import datetime

from pydantic import BaseModel, ConfigDict, EmailStr, Field
from pydantic.alias_generators import to_camel


class Schema(BaseModel):
    model_config = ConfigDict(alias_generator=to_camel, populate_by_name=True, from_attributes=True)


class UserCreate(Schema):
    name: str = Field(min_length=1, max_length=100, examples=["Simeon"])
    email: EmailStr = Field(examples=["simeon@example.com"])
    password: str = Field(min_length=6, max_length=72, examples=["geslo123"])


class UserUpdate(Schema):
    name: str | None = Field(default=None, min_length=1, max_length=100)
    email: EmailStr | None = None


class PasswordChange(Schema):
    old_password: str
    new_password: str = Field(min_length=6, max_length=72)


class UserOut(Schema):
    id: int
    name: str
    email: str
    created_at: datetime


class LoginRequest(Schema):
    email: EmailStr
    password: str


class TokenResponse(Schema):
    access_token: str
    token_type: str = "bearer"
    expires_in: int = Field(description="Veljavnost žetona v sekundah")
    user: UserOut


class ErrorResponse(Schema):
    detail: str
