from datetime import datetime, timezone
from pydantic import AwareDatetime, BaseModel, Field, field_validator
from ..models import GameLevel, GameStatus, Sport
from .common import OptionalText, Trimmed, UserShort
from .venue import VenueShort

MIN_CAPACITY = 2
MAX_CAPACITY = 30
MIN_DURATION = 30
MAX_DURATION = 240
MAX_PRICE = 100_000

def _must_be_future(value: datetime | None) -> datetime | None:
    if value is not None and value <= datetime.now(timezone.utc):
        raise ValueError("The game must start in the future")
    return value

class GameCreate(BaseModel):
    title: Trimmed = Field(min_length=3, max_length=120)
    sport: Sport
    level: GameLevel = GameLevel.ANY
    starts_at: AwareDatetime
    duration_minutes: int = Field(ge=MIN_DURATION, le=MAX_DURATION)
    capacity: int = Field(ge=MIN_CAPACITY, le=MAX_CAPACITY, description="Players in total, the organizer included")
    price: int = Field(default=0, ge=0, le=MAX_PRICE, description="Price per player; 0 means free")
    description: OptionalText = Field(default=None, max_length=1000)
    venue_id: int = Field(ge=1)

    _future = field_validator("starts_at")(_must_be_future)

class GameUpdate(BaseModel):
    """Only the sent fields change. `status` closes / reopens registration or cancels the game."""

    title: Trimmed | None = Field(default=None, min_length=3, max_length=120)
    sport: Sport | None = None
    level: GameLevel | None = None
    starts_at: AwareDatetime | None = None
    duration_minutes: int | None = Field(default=None, ge=MIN_DURATION, le=MAX_DURATION)
    capacity: int | None = Field(default=None, ge=MIN_CAPACITY, le=MAX_CAPACITY)
    price: int | None = Field(default=None, ge=0, le=MAX_PRICE)
    description: OptionalText = Field(default=None, max_length=1000)
    venue_id: int | None = Field(default=None, ge=1)
    status: GameStatus | None = None

    _future = field_validator("starts_at")(_must_be_future)

class GameOut(BaseModel):
    id: int
    title: str
    sport: Sport
    level: GameLevel
    starts_at: datetime
    duration_minutes: int
    capacity: int
    price: int
    description: str | None
    status: GameStatus
    players_count: int
    spots_left: int
    is_past: bool
    venue: VenueShort
    organizer: UserShort
    # Relative to the current user; always false for guests.
    is_joined: bool
    is_organizer: bool
    created_at: datetime

class ParticipantOut(BaseModel):
    user: UserShort
    joined_at: datetime
    is_organizer: bool

class CommentIn(BaseModel):
    text: Trimmed = Field(min_length=1, max_length=1000)

class CommentOut(BaseModel):
    id: int
    text: str
    author: UserShort
    created_at: datetime
    updated_at: datetime | None
    is_author: bool
    # The author and the game's organizer may delete a comment.
    can_delete: bool
