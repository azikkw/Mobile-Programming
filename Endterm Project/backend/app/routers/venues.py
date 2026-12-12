from typing import Literal
from fastapi import APIRouter, Depends, Query, Response, status
from sqlalchemy import or_, select
from sqlalchemy.orm import Session, selectinload
from ..core.database import get_db
from ..deps import get_current_user, get_optional_user
from ..models import Game, GameStatus, Surface, User, Venue
from ..pagination import PageParams, fetch_page
from ..schemas.common import Page, SortOrder
from ..schemas.game import GameOut
from ..schemas.venue import VenueIn, VenueOut
from ..services.game_rules import conflict, forbidden, get_venue_or_404, joined_game_ids
from ..services.serializers import game_out, now_utc, venue_out

router = APIRouter(prefix="/api/venues", tags=["Venues"])

VENUE_SORT_COLUMNS = {
    "name": Venue.name,
    "created_at": Venue.created_at,
    "upcoming_games": Venue.upcoming_games_count,  # type: ignore[attr-defined]
}

def require_venue_owner(venue: Venue, user: User) -> None:
    if venue.created_by_id != user.id:
        raise forbidden("Only the user who added this venue can change it")

@router.get("", response_model=Page[VenueOut])
def list_venues(
    search: str | None = Query(None, max_length=100, description="Part of the name, address or district"),
    district: str | None = Query(None, max_length=80, description="Exact district, case-insensitive"),
    surface: Surface | None = Query(None),
    sort: Literal["name", "created_at", "upcoming_games"] = Query("name"),
    order: SortOrder = Query("asc"),
    params: PageParams = Depends(),
    viewer: User | None = Depends(get_optional_user),
    db: Session = Depends(get_db),
) -> Page[VenueOut]:
    query = select(Venue).options(selectinload(Venue.created_by))

    if search and search.strip():
        pattern = f"%{search.strip()}%"
        query = query.where(or_(Venue.name.ilike(pattern), Venue.address.ilike(pattern), Venue.district.ilike(pattern)))
    if district and district.strip():
        query = query.where(Venue.district.ilike(district.strip()))
    if surface is not None:
        query = query.where(Venue.surface == surface)

    column = VENUE_SORT_COLUMNS[sort]
    query = query.order_by(column.asc() if order == "asc" else column.desc(), Venue.id)

    venues, total = fetch_page(db, query, params)
    return Page.build([venue_out(v, viewer) for v in venues], total, params.page, params.size)

@router.get("/{venue_id}", response_model=VenueOut)
def get_venue(venue_id: int, viewer: User | None = Depends(get_optional_user), db: Session = Depends(get_db)) -> VenueOut:
    return venue_out(get_venue_or_404(db, venue_id), viewer)

@router.post("", response_model=VenueOut, status_code=status.HTTP_201_CREATED)
def create_venue(data: VenueIn, user: User = Depends(get_current_user), db: Session = Depends(get_db)) -> VenueOut:
    venue = Venue(**data.model_dump(), created_by_id=user.id)
    db.add(venue)
    db.commit()
    db.refresh(venue)
    return venue_out(venue, user)

@router.put("/{venue_id}", response_model=VenueOut)
def update_venue(venue_id: int, data: VenueIn, user: User = Depends(get_current_user), db: Session = Depends(get_db)) -> VenueOut:
    venue = get_venue_or_404(db, venue_id)
    require_venue_owner(venue, user)

    for key, value in data.model_dump().items():
        setattr(venue, key, value)

    db.commit()
    db.refresh(venue)
    return venue_out(venue, user)

@router.delete("/{venue_id}", status_code=status.HTTP_204_NO_CONTENT)
def delete_venue(venue_id: int, user: User = Depends(get_current_user), db: Session = Depends(get_db)) -> Response:
    venue = get_venue_or_404(db, venue_id)
    require_venue_owner(venue, user)

    if db.scalar(select(Game.id).where(Game.venue_id == venue.id).limit(1)) is not None:
        raise conflict("This venue has games and cannot be deleted")

    db.delete(venue)
    db.commit()
    return Response(status_code=status.HTTP_204_NO_CONTENT)

@router.get("/{venue_id}/games", response_model=list[GameOut])
def list_venue_games(venue_id: int, viewer: User | None = Depends(get_optional_user), db: Session = Depends(get_db)) -> list[GameOut]:
    """Upcoming, not cancelled games at this venue, soonest first."""
    get_venue_or_404(db, venue_id)

    query = (
        select(Game)
        .options(selectinload(Game.venue), selectinload(Game.organizer))
        .where(Game.venue_id == venue_id, Game.starts_at > now_utc(), Game.status != GameStatus.CANCELLED)
        .order_by(Game.starts_at, Game.id)
    )
    games = list(db.scalars(query).all())
    joined_ids = joined_game_ids(db, viewer, [g.id for g in games])
    return [game_out(g, viewer, joined_ids) for g in games]
