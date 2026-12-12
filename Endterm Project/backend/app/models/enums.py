from enum import StrEnum

class Sport(StrEnum):
    FOOTBALL = "football"
    BASKETBALL = "basketball"
    VOLLEYBALL = "volleyball"

class SkillLevel(StrEnum):
    BEGINNER = "beginner"
    INTERMEDIATE = "intermediate"
    ADVANCED = "advanced"

class GameLevel(StrEnum):
    """Level a game is meant for; ANY means everyone is welcome."""

    ANY = "any"
    BEGINNER = "beginner"
    INTERMEDIATE = "intermediate"
    ADVANCED = "advanced"

class GameStatus(StrEnum):
    OPEN = "open"
    CLOSED = "closed"
    CANCELLED = "cancelled"

class Surface(StrEnum):
    GRASS = "grass"
    ARTIFICIAL = "artificial"
    INDOOR = "indoor"
    HARD_COURT = "hard_court"
    SAND = "sand"
