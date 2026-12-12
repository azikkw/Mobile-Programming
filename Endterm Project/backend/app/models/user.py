from datetime import datetime
from typing import TYPE_CHECKING
from sqlalchemy import DateTime, Integer, String, func
from sqlalchemy.orm import Mapped, mapped_column, relationship
from ..core.database import Base
from .enums import SkillLevel

if TYPE_CHECKING:
    from .comment import Comment
    from .game import Game
    from .participation import Participation
    from .venue import Venue


class User(Base):
    __tablename__ = "users"

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    email: Mapped[str] = mapped_column(String(255), unique=True, index=True)
    full_name: Mapped[str] = mapped_column(String(100))
    password_hash: Mapped[str] = mapped_column(String(255))
    skill_level: Mapped[str] = mapped_column(String(20), default=SkillLevel.BEGINNER)
    bio: Mapped[str | None] = mapped_column(String(300), nullable=True)
    
    # Bumped on logout / password change: every token issued before becomes invalid.
    token_version: Mapped[int] = mapped_column(Integer, default=0)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), server_default=func.now())

    organized_games: Mapped[list["Game"]] = relationship(back_populates="organizer", cascade="all, delete-orphan")
    participations: Mapped[list["Participation"]] = relationship(back_populates="user", cascade="all, delete-orphan")
    comments: Mapped[list["Comment"]] = relationship(back_populates="author", cascade="all, delete-orphan")
    venues: Mapped[list["Venue"]] = relationship(back_populates="created_by")
