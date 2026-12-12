from math import ceil
from typing import Annotated, Generic, Literal, TypeVar
from pydantic import BaseModel, BeforeValidator

T = TypeVar("T")

SortOrder = Literal["asc", "desc"]

def _strip(value: object) -> object:
    return value.strip() if isinstance(value, str) else value

def _empty_to_none(value: object) -> object:
    if isinstance(value, str):
        value = value.strip()
        return value or None
    return value

# Text that is trimmed before validation, so "   " fails min_length=1.
Trimmed = Annotated[str, BeforeValidator(_strip)]

# Optional text where an empty string means "not set".
OptionalText = Annotated[str | None, BeforeValidator(_empty_to_none)]

class Page(BaseModel, Generic[T]):
    items: list[T]
    total: int
    page: int
    size: int
    pages: int

    @classmethod
    def build(cls, items: list, total: int, page: int, size: int) -> "Page[T]":
        return cls(items=items, total=total, page=page, size=size, pages=ceil(total / size) if total else 0)

class UserShort(BaseModel):
    """How another user is shown next to games, comments and venues."""

    id: int
    full_name: str
    skill_level: str
