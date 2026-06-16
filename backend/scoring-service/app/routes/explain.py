from fastapi import APIRouter, Depends, HTTPException, status
from sqlalchemy.orm import Session
from ..database import get_db
from ..models import HistoriqueScore
from ..auth import get_current_user
from typing import List
from ..schemas.response import FacteurPrincipal

router = APIRouter()

@router.get("/explain/{dossier_id}", response_model=List[FacteurPrincipal])
async def get_explanation(dossier_id: int, db: Session = Depends(get_db), current_user: dict = Depends(get_current_user)):
    entry = db.query(HistoriqueScore).filter(
        HistoriqueScore.dossier_id == dossier_id
    ).order_by(HistoriqueScore.created_at.desc()).first()
    
    if not entry:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail=f"No scoring explanation found for dossier {dossier_id}"
        )
    
    factors = entry.facteurs_principaux or []
    return [FacteurPrincipal(**f) for f in factors]
