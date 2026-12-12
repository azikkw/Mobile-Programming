from datetime import datetime
from pydantic import BaseModel, Field
from ..models import Surface
from .common import OptionalText, Trimmed, UserShort

class VenueIn(BaseModel):
    name: Trimmed = Field(min_length=2, max_length=120)
    address: Trimmed = Field(min_length=3, max_length=200)
    district: Trimmed = Field(min_length=2, max_length=80)
    surface: Surface
    description: OptionalText = Field(default=None, max_length=500)

class VenueOut(BaseModel):
    id: int
    name: str
    address: str
    district: str
    surface: Surface
    description: str | None
    created_by: UserShort | None
    upcoming_games_count: int
    is_owner: bool
    created_at: datetime

class VenueShort(BaseModel):
    id: int
    name: str
    address: str
    district: str
