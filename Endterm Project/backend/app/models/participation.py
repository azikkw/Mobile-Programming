from datetime import datetime
from typing import TYPE_CHECKING
from sqlalchemy import DateTime, ForeignKey, Integer, UniqueConstraint, func
from sqlalchemy.orm import Mapped, mapped_column, relationship
from ..core.database import Base

if TYPE_CHECKING:
    from .game import Game
    from .user import User

class Participation(Base):
    """Many-to-many link: a user plays in a game. The organizer is the first participant."""

    __tablename__ = "participations"
    __table_args__ = (UniqueConstraint("game_id", "user_id", name="uq_participation_game_user"),)

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    game_id: Mapped[int] = mapped_column(ForeignKey("games.id", ondelete="CASCADE"), index=True)
    user_id: Mapped[int] = mapped_column(ForeignKey("users.id", ondelete="CASCADE"), index=True)
    joined_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), server_default=func.now())

    game: Mapped["Game"] = relationship(back_populates="participations")
    user: Mapped["User"] = relationship(back_populates="participations")
