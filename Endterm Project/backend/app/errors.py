from fastapi import HTTPException, status

def field_error(field: str, message: str) -> HTTPException:
    """A 422 shaped exactly like FastAPI's own validation errors, so the frontend shows it under the field."""
    return HTTPException(
        status_code=status.HTTP_422_UNPROCESSABLE_ENTITY,
        detail=[{"loc": ["body", field], "msg": message, "type": "value_error"}],
    )
