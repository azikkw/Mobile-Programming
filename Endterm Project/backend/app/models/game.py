from datetime import datetime
from typing import TYPE_CHECKING
from sqlalchemy import DateTime, ForeignKey, Integer, String, func
from sqlalchemy.orm import Mapped, mapped_column, relationship
from ..core.database import Base
from .enums import GameStatus

if TYPE_CHECKING:
    from .comment import Comment
    from .participation import Participation
    from .user import User
    from .venue import Venue

class Game(Base):
    __tablename__ = "games"

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    title: Mapped[str] = mapped_column(String(120))
    sport: Mapped[str] = mapped_column(String(20), index=True)
    level: Mapped[str] = mapped_column(String(20))
    starts_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), index=True)
    duration_minutes: Mapped[int] = mapped_column(Integer)
    capacity: Mapped[int] = mapped_column(Integer)
    price: Mapped[int] = mapped_column(Integer, default=0)
    description: Mapped[str | None] = mapped_column(String(1000), nullable=True)
    status: Mapped[str] = mapped_column(String(20), default=GameStatus.OPEN, index=True)

    # A venue with games cannot be deleted (RESTRICT); deleting the organizer deletes their games.
    venue_id: Mapped[int] = mapped_column(ForeignKey("venues.id", ondelete="RESTRICT"), index=True)
    organizer_id: Mapped[int] = mapped_column(ForeignKey("users.id", ondelete="CASCADE"), index=True)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), server_default=func.now())
    updated_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), onupdate=func.now(), nullable=True)

    venue: Mapped["Venue"] = relationship(back_populates="games")
    organizer: Mapped["User"] = relationship(back_populates="organized_games")
    participations: Mapped[list["Participation"]] = relationship(back_populates="game", cascade="all, delete-orphan")
    comments: Mapped[list["Comment"]] = relationship(back_populates="game", cascade="all, delete-orphan")
