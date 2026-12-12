from fastapi import APIRouter, Depends, HTTPException, Response, status
from sqlalchemy import select
from sqlalchemy.orm import Session
from ..core.config import settings
from ..core.database import get_db
from ..core.security import create_access_token, hash_password, verify_password
from ..deps import get_current_user
from ..models import User
from ..schemas.auth import LoginIn, RegisterIn, TokenOut
from ..schemas.user import UserOut

router = APIRouter(prefix="/api/auth", tags=["Auth"])

def issue_token(user: User) -> TokenOut:
    return TokenOut(
        access_token=create_access_token(user.id, user.token_version),
        expires_in=settings.jwt_expire_minutes * 60,
        user=UserOut.model_validate(user),
    )

@router.post("/register", response_model=TokenOut, status_code=status.HTTP_201_CREATED)
def register(data: RegisterIn, db: Session = Depends(get_db)) -> TokenOut:
    """Creates an account and logs the new user in right away."""
    if db.scalar(select(User.id).where(User.email == data.email)) is not None:
        raise HTTPException(status_code=status.HTTP_409_CONFLICT, detail="This email is already registered")

    user = User(
        email=data.email,
        full_name=data.full_name,
        password_hash=hash_password(data.password),
        skill_level=data.skill_level,
    )
    db.add(user)
    db.commit()
    db.refresh(user)

    return issue_token(user)

@router.post("/login", response_model=TokenOut)
def login(data: LoginIn, db: Session = Depends(get_db)) -> TokenOut:
    user = db.scalar(select(User).where(User.email == data.email))
    if user is None or not verify_password(data.password, user.password_hash):
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Invalid email or password",
            headers={"WWW-Authenticate": "Bearer"},
        )
    return issue_token(user)

@router.post("/logout", status_code=status.HTTP_204_NO_CONTENT)
def logout(user: User = Depends(get_current_user), db: Session = Depends(get_db)) -> Response:
    """Revokes the user's tokens on the server: the current token stops working immediately."""
    user.token_version += 1
    db.commit()
    return Response(status_code=status.HTTP_204_NO_CONTENT)

@router.get("/me", response_model=UserOut)
def me(user: User = Depends(get_current_user)) -> User:
    return user
