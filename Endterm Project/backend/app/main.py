from contextlib import asynccontextmanager
from collections.abc import AsyncIterator
from fastapi import Depends, FastAPI, Request, status
from fastapi.responses import JSONResponse
from sqlalchemy import text
from sqlalchemy.exc import IntegrityError
from sqlalchemy.orm import Session
from . import models  # noqa: F401  (registers all tables and computed columns)
from .core.config import settings
from .core.database import Base, engine, get_db
from .routers import auth, comments, games, users, venues

@asynccontextmanager
async def lifespan(_app: FastAPI) -> AsyncIterator[None]:
    Base.metadata.create_all(bind=engine)
    yield

app = FastAPI(
    title=f"{settings.app_name} API",
    description=(
        "PickUp helps people find and organize pickup games (football, basketball, volleyball) "
        "at venues in their city.\n\n"
        "**Guests** can browse games and venues. **Logged-in users** create games (becoming the organizer), "
        "join and leave games, see who plays and discuss each game, add venues and manage their account.\n\n"
        "To call protected endpoints here: register or log in, copy `access_token`, press **Authorize** and paste it."
    ),
    version="1.0.0",
    lifespan=lifespan,
)

@app.exception_handler(IntegrityError)
async def integrity_error_handler(_request: Request, _exc: IntegrityError) -> JSONResponse:
    # Safety net for races that slip past the explicit checks (e.g. two joins at the same moment).
    return JSONResponse(status_code=status.HTTP_409_CONFLICT, content={"detail": "Conflict with existing data"})

@app.get("/api/health", tags=["Health"])
def health(db: Session = Depends(get_db)) -> dict[str, str]:
    db.execute(text("SELECT 1"))
    return {"status": "ok"}

app.include_router(auth.router)
app.include_router(users.router)
app.include_router(venues.router)
app.include_router(games.router)
app.include_router(comments.router)
