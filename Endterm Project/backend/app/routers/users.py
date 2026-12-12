from typing import Literal
from fastapi import APIRouter, Depends, Query, Response, status
from sqlalchemy import select
from sqlalchemy.orm import Session, selectinload
from ..core.database import get_db
from ..core.security import hash_password, verify_password
from ..deps import get_current_user
from ..errors import field_error
from ..models import Game, Participation, User
from ..pagination import PageParams, fetch_page
from ..schemas.auth import TokenOut
from ..schemas.common import Page
from ..schemas.game import GameOut
from ..schemas.user import AccountDelete, PasswordChange, ProfileUpdate, UserOut
from ..services.game_rules import joined_game_ids
from ..services.serializers import game_out, now_utc
from .auth import issue_token

router = APIRouter(prefix="/api/users/me", tags=["My account"])

@router.patch("", response_model=UserOut)
def update_profile(data: ProfileUpdate, user: User = Depends(get_current_user), db: Session = Depends(get_db)) -> User:
    changes = data.model_dump(exclude_unset=True)
    # null clears the bio; for the other fields it means "no change".
    changes = {key: value for key, value in changes.items() if value is not None or key == "bio"}

    for key, value in changes.items():
        setattr(user, key, value)

    db.commit()
    db.refresh(user)
    return user

@router.put("/password", response_model=TokenOut)
def change_password(data: PasswordChange, user: User = Depends(get_current_user), db: Session = Depends(get_db)) -> TokenOut:
    """Changes the password and logs out every other session; returns a fresh token for this one."""
    if not verify_password(data.current_password, user.password_hash):
        raise field_error("current_password", "Current password is incorrect")

    user.password_hash = hash_password(data.new_password)
    user.token_version += 1
    db.commit()
    db.refresh(user)

    return issue_token(user)

@router.delete("", status_code=status.HTTP_204_NO_CONTENT)
def delete_account(data: AccountDelete, user: User = Depends(get_current_user), db: Session = Depends(get_db)) -> Response:
    """Deletes the account, the games it organizes, its participations and comments. Venues it added stay."""
    if not verify_password(data.password, user.password_hash):
        raise field_error("password", "Password is incorrect")

    db.delete(user)
    db.commit()
    return Response(status_code=status.HTTP_204_NO_CONTENT)

@router.get("/games", response_model=Page[GameOut])
def my_games(
    role: Literal["organizer", "player"] = Query("player", description="organizer: games I created; player: games I joined"),
    when: Literal["upcoming", "past"] = Query("upcoming"),
    params: PageParams = Depends(),
    user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
) -> Page[GameOut]:
    query = select(Game).options(selectinload(Game.venue), selectinload(Game.organizer))

    if role == "organizer":
        query = query.where(Game.organizer_id == user.id)
    else:
        joined = select(Participation.game_id).where(Participation.user_id == user.id)
        query = query.where(Game.id.in_(joined), Game.organizer_id != user.id)

    now = now_utc()
    if when == "upcoming":
        query = query.where(Game.starts_at > now).order_by(Game.starts_at.asc(), Game.id)
    else:
        query = query.where(Game.starts_at <= now).order_by(Game.starts_at.desc(), Game.id)

    games, total = fetch_page(db, query, params)
    joined_ids = joined_game_ids(db, user, [g.id for g in games])
    return Page.build([game_out(g, user, joined_ids) for g in games], total, params.page, params.size)
