from fastapi import Depends, HTTPException, status
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer
from sqlalchemy.orm import Session
from .core.database import get_db
from .core.security import decode_access_token
from .models import User

bearer_scheme = HTTPBearer(auto_error=False, description="Paste the access_token from /api/auth/login")

def _unauthorized(detail: str) -> HTTPException:
    return HTTPException(
        status_code=status.HTTP_401_UNAUTHORIZED,
        detail=detail,
        headers={"WWW-Authenticate": "Bearer"},
    )

def _user_from_token(token: str, db: Session) -> User | None:
    payload = decode_access_token(token)
    if payload is None:
        return None
    user = db.get(User, payload.user_id)
    # A token issued before logout or a password change has an old version.
    if user is None or user.token_version != payload.version:
        return None
    return user

def get_current_user(
    credentials: HTTPAuthorizationCredentials | None = Depends(bearer_scheme),
    db: Session = Depends(get_db),
) -> User:
    """Protected endpoints: 401 when the token is missing, invalid, expired or revoked."""
    if credentials is None:
        raise _unauthorized("Not authenticated")

    user = _user_from_token(credentials.credentials, db)
    if user is None:
        raise _unauthorized("Invalid or expired token")
    return user

def get_optional_user(
    credentials: HTTPAuthorizationCredentials | None = Depends(bearer_scheme),
    db: Session = Depends(get_db),
) -> User | None:
    """Public endpoints that show extra info to logged-in users. A bad token just means "guest"."""
    if credentials is None:
        return None
    return _user_from_token(credentials.credentials, db)
