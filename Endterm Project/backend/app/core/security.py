from dataclasses import dataclass
from datetime import datetime, timedelta, timezone
import bcrypt
import jwt
from .config import settings

def hash_password(password: str) -> str:
    return bcrypt.hashpw(password.encode("utf-8"), bcrypt.gensalt()).decode("utf-8")

def verify_password(password: str, password_hash: str) -> bool:
    try:
        return bcrypt.checkpw(password.encode("utf-8"), password_hash.encode("utf-8"))
    except ValueError:
        return False

@dataclass(frozen=True)
class TokenPayload:
    user_id: int
    version: int

def create_access_token(user_id: int, token_version: int) -> str:
    """`ver` ties the token to the user's token_version: logout bumps the version and kills the token."""
    now = datetime.now(timezone.utc)
    payload = {
        "sub": str(user_id),
        "ver": token_version,
        "iat": now,
        "exp": now + timedelta(minutes=settings.jwt_expire_minutes),
    }
    return jwt.encode(payload, settings.jwt_secret, algorithm=settings.jwt_algorithm)

def decode_access_token(token: str) -> TokenPayload | None:
    """None if the token is malformed, has a wrong signature or is expired."""
    try:
        payload = jwt.decode(token, settings.jwt_secret, algorithms=[settings.jwt_algorithm])
        return TokenPayload(user_id=int(payload["sub"]), version=int(payload["ver"]))
    except (jwt.PyJWTError, KeyError, ValueError, TypeError):
        return None
