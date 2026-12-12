from typing import Literal
from fastapi import APIRouter, Depends, HTTPException, Query, Response, status
from sqlalchemy import select
from sqlalchemy.orm import Session, selectinload
from ..core.database import get_db
from ..deps import get_current_user
from ..models import Comment, Game, User
from ..pagination import PageParams, fetch_page
from ..schemas.common import Page
from ..schemas.game import CommentIn, CommentOut
from ..services.game_rules import forbidden, get_game_or_404
from ..services.serializers import comment_out

router = APIRouter(tags=["Comments"])

def _get_comment_or_404(db: Session, comment_id: int) -> Comment:
    query = (
        select(Comment)
        .options(selectinload(Comment.author), selectinload(Comment.game))
        .where(Comment.id == comment_id)
    )
    comment = db.scalar(query)
    if comment is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Comment not found")
    return comment

@router.get("/api/games/{game_id}/comments", response_model=Page[CommentOut])
def list_comments(
    game_id: int,
    order: Literal["asc", "desc"] = Query("desc", description="desc: newest first"),
    params: PageParams = Depends(),
    user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
) -> Page[CommentOut]:
    """The game's discussion: visible to logged-in users only."""
    game = get_game_or_404(db, game_id)
    query = select(Comment).options(selectinload(Comment.author)).where(Comment.game_id == game_id)
    query = query.order_by(Comment.created_at.asc() if order == "asc" else Comment.created_at.desc(), Comment.id)

    comments, total = fetch_page(db, query, params)
    return Page.build([comment_out(c, user, game.organizer_id) for c in comments], total, params.page, params.size)

@router.post("/api/games/{game_id}/comments", response_model=CommentOut, status_code=status.HTTP_201_CREATED)
def create_comment(game_id: int, data: CommentIn, user: User = Depends(get_current_user), db: Session = Depends(get_db)) -> CommentOut:
    game = get_game_or_404(db, game_id)
    comment = Comment(game_id=game.id, author_id=user.id, text=data.text)
    db.add(comment)
    db.commit()
    return comment_out(_get_comment_or_404(db, comment.id), user, game.organizer_id)

@router.patch("/api/comments/{comment_id}", response_model=CommentOut)
def update_comment(comment_id: int, data: CommentIn, user: User = Depends(get_current_user), db: Session = Depends(get_db)) -> CommentOut:
    comment = _get_comment_or_404(db, comment_id)
    if comment.author_id != user.id:
        raise forbidden("You can edit only your own comments")

    comment.text = data.text
    db.commit()
    db.expire_all()
    updated = _get_comment_or_404(db, comment_id)
    return comment_out(updated, user, updated.game.organizer_id)

@router.delete("/api/comments/{comment_id}", status_code=status.HTTP_204_NO_CONTENT)
def delete_comment(comment_id: int, user: User = Depends(get_current_user), db: Session = Depends(get_db)) -> Response:
    """The author, or the organizer of the game (moderation), can delete a comment."""
    comment = _get_comment_or_404(db, comment_id)
    game: Game = comment.game
    if comment.author_id != user.id and game.organizer_id != user.id:
        raise forbidden("You can delete only your own comments or comments in games you organize")

    db.delete(comment)
    db.commit()
    return Response(status_code=status.HTTP_204_NO_CONTENT)
