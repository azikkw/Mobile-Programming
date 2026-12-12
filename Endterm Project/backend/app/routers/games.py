from typing import Literal
from fastapi import APIRouter, Depends, HTTPException, Query, Response, status
from pydantic import AwareDatetime
from sqlalchemy import or_, select
from sqlalchemy.orm import Session, selectinload
from ..core.database import get_db
from ..deps import get_current_user, get_optional_user
from ..models import Game, GameLevel, GameStatus, Participation, Sport, User, Venue
from ..pagination import PageParams, fetch_page
from ..schemas.common import Page, SortOrder
from ..schemas.game import GameCreate, GameOut, GameUpdate, ParticipantOut
from ..services import game_rules
from ..services.serializers import game_out, now_utc, participant_out

router = APIRouter(prefix="/api/games", tags=["Games"])

GAME_SORT_COLUMNS = {
    "starts_at": Game.starts_at,
    "price": Game.price,
    "spots_left": Game.capacity - Game.players_count,
    "created_at": Game.created_at,
}

def _game_response(db: Session, game_id: int, viewer: User | None) -> GameOut:
    game = game_rules.get_game_or_404(db, game_id)
    return game_out(game, viewer, game_rules.joined_game_ids(db, viewer, [game.id]))

@router.get("", response_model=Page[GameOut])
def list_games(
    search: str | None = Query(None, max_length=100, description="Part of the title, venue name or district"),
    sport: Sport | None = Query(None),
    level: GameLevel | None = Query(None),
    venue_id: int | None = Query(None, ge=1),
    status_filter: GameStatus | None = Query(None, alias="status", description="By default cancelled games are hidden"),
    when: Literal["upcoming", "past", "all"] = Query("upcoming"),
    starts_after: AwareDatetime | None = Query(None, description="ISO date-time with timezone"),
    starts_before: AwareDatetime | None = Query(None, description="ISO date-time with timezone"),
    available: bool = Query(False, description="Only open games with free spots"),
    sort: Literal["starts_at", "price", "spots_left", "created_at"] = Query("starts_at"),
    order: SortOrder = Query("asc"),
    params: PageParams = Depends(),
    viewer: User | None = Depends(get_optional_user),
    db: Session = Depends(get_db),
) -> Page[GameOut]:
    if starts_after and starts_before and starts_after > starts_before:
        raise HTTPException(status_code=status.HTTP_400_BAD_REQUEST, detail="starts_after must be before starts_before")

    query = (
        select(Game)
        .join(Game.venue)
        .options(selectinload(Game.venue), selectinload(Game.organizer))
    )

    if search and search.strip():
        pattern = f"%{search.strip()}%"
        query = query.where(or_(Game.title.ilike(pattern), Venue.name.ilike(pattern), Venue.district.ilike(pattern)))
    if sport is not None:
        query = query.where(Game.sport == sport)
    if level is not None:
        query = query.where(Game.level == level)
    if venue_id is not None:
        query = query.where(Game.venue_id == venue_id)
    if status_filter is not None:
        query = query.where(Game.status == status_filter)
    else:
        query = query.where(Game.status != GameStatus.CANCELLED)

    now = now_utc()
    if when == "upcoming":
        query = query.where(Game.starts_at > now)
    elif when == "past":
        query = query.where(Game.starts_at <= now)

    if starts_after is not None:
        query = query.where(Game.starts_at >= starts_after)
    if starts_before is not None:
        query = query.where(Game.starts_at <= starts_before)
    if available:
        query = query.where(Game.status == GameStatus.OPEN, Game.players_count < Game.capacity)

    column = GAME_SORT_COLUMNS[sort]
    query = query.order_by(column.asc() if order == "asc" else column.desc(), Game.starts_at, Game.id)

    games, total = fetch_page(db, query, params)
    joined_ids = game_rules.joined_game_ids(db, viewer, [g.id for g in games])
    return Page.build([game_out(g, viewer, joined_ids) for g in games], total, params.page, params.size)

@router.get("/{game_id}", response_model=GameOut)
def get_game(game_id: int, viewer: User | None = Depends(get_optional_user), db: Session = Depends(get_db)) -> GameOut:
    return _game_response(db, game_id, viewer)

@router.post("", response_model=GameOut, status_code=status.HTTP_201_CREATED)
def create_game(data: GameCreate, user: User = Depends(get_current_user), db: Session = Depends(get_db)) -> GameOut:
    """The creator becomes the organizer and takes the first spot."""
    game_rules.get_venue_or_404(db, data.venue_id)

    game = Game(**data.model_dump(), organizer_id=user.id)
    game.participations.append(Participation(user_id=user.id))
    db.add(game)
    db.commit()

    return _game_response(db, game.id, user)

@router.patch("/{game_id}", response_model=GameOut)
def update_game(
    game_id: int, data: GameUpdate, user: User = Depends(get_current_user), db: Session = Depends(get_db)
) -> GameOut:
    game = game_rules.get_game_or_404(db, game_id)
    game_rules.require_organizer(game, user)
    game_rules.apply_update(db, game, data)
    db.commit()

    db.expire_all()
    return _game_response(db, game_id, user)

@router.delete("/{game_id}", status_code=status.HTTP_204_NO_CONTENT)
def delete_game(game_id: int, user: User = Depends(get_current_user), db: Session = Depends(get_db)) -> Response:
    game = game_rules.get_game_or_404(db, game_id)
    game_rules.require_organizer(game, user)

    db.delete(game)
    db.commit()
    return Response(status_code=status.HTTP_204_NO_CONTENT)


@router.get("/{game_id}/participants", response_model=list[ParticipantOut])
def list_participants(game_id: int, _user: User = Depends(get_current_user), db: Session = Depends(get_db)) -> list[ParticipantOut]:
    """Who plays: visible to logged-in users only."""
    game = game_rules.get_game_or_404(db, game_id)
    query = (
        select(Participation)
        .options(selectinload(Participation.user))
        .where(Participation.game_id == game_id)
        .order_by(Participation.joined_at, Participation.id)
    )
    return [participant_out(p, game.organizer_id) for p in db.scalars(query).all()]

@router.post("/{game_id}/participants", response_model=GameOut, status_code=status.HTTP_201_CREATED)
def join_game(game_id: int, user: User = Depends(get_current_user), db: Session = Depends(get_db)) -> GameOut:
    """The current user joins the game. Returns the updated game."""
    game = game_rules.get_game_or_404(db, game_id)
    game_rules.join(db, game, user)
    db.commit()

    db.expire_all()
    return _game_response(db, game_id, user)

@router.delete("/{game_id}/participants/{user_id}", response_model=GameOut)
def remove_participant(
    game_id: int, user_id: int, user: User = Depends(get_current_user), db: Session = Depends(get_db)
) -> GameOut:
    """Leave the game (your own id) or, as the organizer, remove another player. Returns the updated game."""
    game = game_rules.get_game_or_404(db, game_id)
    game_rules.remove_participant(db, game, user, user_id)
    db.commit()

    db.expire_all()
    return _game_response(db, game_id, user)
