import os
from sqlalchemy.engine import URL

MIN_JWT_SECRET_LENGTH = 32

def _required(name: str) -> str:
    value = os.getenv(name)
    if not value:
        raise RuntimeError(f"Environment variable {name} is required")
    return value

class Settings:
    """All configuration comes from environment variables; nothing secret lives in the code."""

    def __init__(self) -> None:
        self.app_name = os.getenv("APP_NAME", "PickUp")

        self.database_url = URL.create(
            drivername="postgresql+psycopg2",
            username=_required("POSTGRES_USER"),
            password=_required("POSTGRES_PASSWORD"),
            host=os.getenv("POSTGRES_HOST", "db"),
            port=int(os.getenv("POSTGRES_PORT", "5432")),
            database=_required("POSTGRES_DB"),
        )

        self.jwt_secret = _required("JWT_SECRET")
        if len(self.jwt_secret) < MIN_JWT_SECRET_LENGTH:
            raise RuntimeError(f"JWT_SECRET must be at least {MIN_JWT_SECRET_LENGTH} characters long")
        self.jwt_algorithm = "HS256"
        self.jwt_expire_minutes = int(os.getenv("JWT_EXPIRE_MINUTES", "60"))


settings = Settings()
