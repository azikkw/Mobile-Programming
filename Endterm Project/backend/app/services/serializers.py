"""ORM objects -> response schemas, including fields that depend on who is asking."""

from datetime import datetime, timezone
from ..models import Comment, Game, Participation, User, Venue
from ..schemas.common import UserShort
from ..schemas.game import CommentOut, GameOut, ParticipantOut
from ..schemas.venue import VenueOut, VenueShort

def now_utc() -> datetime:
    return datetime.now(timezone.utc)

def user_short(user: User) -> UserShort:
    return UserShort(id=user.id, full_name=user.full_name, skill_level=user.skill_level)

def venue_short(venue: Venue) -> VenueShort:
    return VenueShort(id=venue.id, name=venue.name, address=venue.address, district=venue.district)

def venue_out(venue: Venue, viewer: User | None) -> VenueOut:
    return VenueOut(
        id=venue.id,
        name=venue.name,
        address=venue.address,
        district=venue.district,
        surface=venue.surface,
        description=venue.description,
        created_by=user_short(venue.created_by) if venue.created_by else None,
        upcoming_games_count=venue.upcoming_games_count,
        is_owner=viewer is not None and venue.created_by_id == viewer.id,
        created_at=venue.created_at,
    )

def game_out(game: Game, viewer: User | None, joined_ids: set[int] | None = None) -> GameOut:
    """`joined_ids`: ids of the games the viewer plays in (pre-loaded for lists to avoid N+1 queries)."""
    is_joined = joined_ids is not None and game.id in joined_ids
    return GameOut(
        id=game.id,
        title=game.title,
        sport=game.sport,
        level=game.level,
        starts_at=game.starts_at,
        duration_minutes=game.duration_minutes,
        capacity=game.capacity,
        price=game.price,
        description=game.description,
        status=game.status,
        players_count=game.players_count,
        spots_left=max(game.capacity - game.players_count, 0),
        is_past=game.starts_at <= now_utc(),
        venue=venue_short(game.venue),
        organizer=user_short(game.organizer),
        is_joined=is_joined,
        is_organizer=viewer is not None and game.organizer_id == viewer.id,
        created_at=game.created_at,
    )

def participant_out(participation: Participation, organizer_id: int) -> ParticipantOut:
    return ParticipantOut(
        user=user_short(participation.user),
        joined_at=participation.joined_at,
        is_organizer=participation.user_id == organizer_id,
    )

def comment_out(comment: Comment, viewer: User, organizer_id: int) -> CommentOut:
    is_author = comment.author_id == viewer.id
    return CommentOut(
        id=comment.id,
        text=comment.text,
        author=user_short(comment.author),
        created_at=comment.created_at,
        updated_at=comment.updated_at,
        is_author=is_author,
        can_delete=is_author or organizer_id == viewer.id,
    )
