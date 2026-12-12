from sqlalchemy import func, select
from sqlalchemy.orm import column_property

from .comment import Comment
from .enums import GameLevel, GameStatus, SkillLevel, Sport, Surface
from .game import Game
from .participation import Participation
from .user import User
from .venue import Venue

# Computed in SQL, so it can be used for filtering ("only games with free spots") and sorting.
Game.players_count = column_property(  # type: ignore[assignment]
    select(func.count(Participation.id))
    .where(Participation.game_id == Game.id)
    .correlate_except(Participation)
    .scalar_subquery()
)

# Upcoming, not cancelled games at a venue; shown on venue cards and usable for sorting.
Venue.upcoming_games_count = column_property(  # type: ignore[attr-defined]
    select(func.count(Game.id))
    .where(Game.venue_id == Venue.id, Game.starts_at > func.now(), Game.status != GameStatus.CANCELLED)
    .correlate_except(Game)
    .scalar_subquery()
)

__all__ = [
    "Comment",
    "Game",
    "GameLevel",
    "GameStatus",
    "Participation",
    "SkillLevel",
    "Sport",
    "Surface",
    "User",
    "Venue",
]
