from pydantic import BaseModel, EmailStr, Field, field_validator
from ..models import SkillLevel
from .common import Trimmed
from .user import PASSWORD_MAX_LENGTH, PASSWORD_MIN_LENGTH, UserOut

class RegisterIn(BaseModel):
    email: EmailStr
    full_name: Trimmed = Field(min_length=2, max_length=100)
    password: str = Field(min_length=PASSWORD_MIN_LENGTH, max_length=PASSWORD_MAX_LENGTH)
    skill_level: SkillLevel = SkillLevel.BEGINNER

    @field_validator("email")
    @classmethod
    def lower_email(cls, value: str) -> str:
        return value.lower()

class LoginIn(BaseModel):
    email: EmailStr
    password: str = Field(min_length=1, max_length=PASSWORD_MAX_LENGTH)

    @field_validator("email")
    @classmethod
    def lower_email(cls, value: str) -> str:
        return value.lower()

class TokenOut(BaseModel):
    access_token: str
    token_type: str = "bearer"
    expires_in: int
    user: UserOut
