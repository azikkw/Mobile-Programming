from fastapi import Query
from sqlalchemy import Select, func, select
from sqlalchemy.orm import Session

MAX_PAGE_SIZE = 100

class PageParams:
    def __init__(
        self,
        page: int = Query(1, ge=1, description="Page number, starting from 1"),
        size: int = Query(10, ge=1, le=MAX_PAGE_SIZE, description=f"Items per page (1-{MAX_PAGE_SIZE})"),
    ) -> None:
        self.page = page
        self.size = size

    @property
    def offset(self) -> int:
        return (self.page - 1) * self.size

def count_rows(db: Session, query: Select) -> int:
    return db.scalar(select(func.count()).select_from(query.order_by(None).subquery())) or 0

def fetch_page(db: Session, query: Select, params: PageParams) -> tuple[list, int]:
    """Returns the rows of the requested page and the total number of rows."""
    total = count_rows(db, query)
    items = list(db.scalars(query.offset(params.offset).limit(params.size)).unique().all())
    return items, total
