"""Business rules of games. Routers stay thin and call these functions."""

from fastapi import HTTPException, status
from sqlalchemy import select
from sqlalchemy.orm import Session, selectinload
from ..models import Game, GameStatus, Participation, User, Venue
from ..schemas.game import GameUpdate
from .serializers import now_utc

def conflict(detail: str) -> HTTPException:
    return HTTPException(status_code=status.HTTP_409_CONFLICT, detail=detail)

def forbidden(detail: str) -> HTTPException:
    return HTTPException(status_code=status.HTTP_403_FORBIDDEN, detail=detail)

def not_found(detail: str) -> HTTPException:
    return HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail=detail)

def get_game_or_404(db: Session, game_id: int) -> Game:
    query = (
        select(Game)
        .options(selectinload(Game.venue), selectinload(Game.organizer))
        .where(Game.id == game_id)
    )
    game = db.scalar(query)
    if game is None:
        raise not_found("Game not found")
    return game

def get_venue_or_404(db: Session, venue_id: int) -> Venue:
    venue = db.get(Venue, venue_id)
    if venue is None:
        raise not_found("Venue not found")
    return venue

def is_past(game: Game) -> bool:
    return game.starts_at <= now_utc()

def require_organizer(game: Game, user: User) -> None:
    if game.organizer_id != user.id:
        raise forbidden("Only the organizer of this game can do this")

def ensure_editable(game: Game) -> None:
    if game.status == GameStatus.CANCELLED:
        raise conflict("A cancelled game cannot be changed")
    if is_past(game):
        raise conflict("A game that has already started cannot be changed")

def apply_update(db: Session, game: Game, data: GameUpdate) -> None:
    """Organizer edits a game. Fields that were not sent stay as they are."""
    ensure_editable(game)

    changes = data.model_dump(exclude_unset=True)
    # null is meaningful only for the description ("remove it"); elsewhere it means "no change".
    changes = {key: value for key, value in changes.items() if value is not None or key == "description"}

    if "capacity" in changes and changes["capacity"] < game.players_count:
        raise conflict(f"Capacity cannot be less than the {game.players_count} players already in the game")
    if "venue_id" in changes:
        get_venue_or_404(db, changes["venue_id"])

    for key, value in changes.items():
        setattr(game, key, value)

def join(db: Session, game: Game, user: User) -> Participation:
    if game.status == GameStatus.CANCELLED:
        raise conflict("This game is cancelled")
    if is_past(game):
        raise conflict("This game has already started")
    if game.status == GameStatus.CLOSED:
        raise conflict("The organizer has closed registration for this game")

    already = db.scalar(select(Participation.id).where(Participation.game_id == game.id, Participation.user_id == user.id))
    if already is not None:
        raise conflict("You are already in this game")
    if game.players_count >= game.capacity:
        raise conflict("No spots left in this game")

    participation = Participation(game_id=game.id, user_id=user.id)
    db.add(participation)
    return participation

def remove_participant(db: Session, game: Game, actor: User, user_id: int) -> None:
    """A player leaves (actor == user) or the organizer removes a player."""
    if user_id == game.organizer_id:
        raise conflict("The organizer cannot leave their own game; cancel or delete it instead")
    if actor.id != user_id:
        require_organizer(game, actor)
    if is_past(game):
        raise conflict("This game has already started")

    participation = db.scalar(
        select(Participation).where(Participation.game_id == game.id, Participation.user_id == user_id)
    )
    if participation is None:
        raise not_found("This user is not in the game")

    db.delete(participation)

def joined_game_ids(db: Session, user: User | None, game_ids: list[int]) -> set[int]:
    if user is None or not game_ids:
        return set()
    query = select(Participation.game_id).where(Participation.user_id == user.id, Participation.game_id.in_(game_ids))
    return set(db.scalars(query).all())
