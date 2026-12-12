from datetime import datetime
from pydantic import BaseModel, ConfigDict, Field, model_validator
from ..models import SkillLevel
from .common import OptionalText, Trimmed

PASSWORD_MIN_LENGTH = 8
PASSWORD_MAX_LENGTH = 128

class UserOut(BaseModel):
    """The current user's own account."""

    model_config = ConfigDict(from_attributes=True)

    id: int
    email: str
    full_name: str
    skill_level: SkillLevel
    bio: str | None
    created_at: datetime

class ProfileUpdate(BaseModel):
    """Only the sent fields change."""

    full_name: Trimmed | None = Field(default=None, min_length=2, max_length=100)
    skill_level: SkillLevel | None = None
    bio: OptionalText = Field(default=None, max_length=300)

class PasswordChange(BaseModel):
    current_password: str = Field(min_length=1, max_length=PASSWORD_MAX_LENGTH)
    new_password: str = Field(min_length=PASSWORD_MIN_LENGTH, max_length=PASSWORD_MAX_LENGTH)

    @model_validator(mode="after")
    def different_passwords(self) -> "PasswordChange":
        if self.current_password == self.new_password:
            raise ValueError("New password must be different from the current one")
        return self

class AccountDelete(BaseModel):
    """Deleting an account requires the password, so a stolen token alone cannot do it."""

    password: str = Field(min_length=1, max_length=PASSWORD_MAX_LENGTH)
