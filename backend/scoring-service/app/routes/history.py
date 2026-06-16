from fastapi import APIRouter, Depends, HTTPException, status
from sqlalchemy.orm import Session
from ..database import get_db
from ..models import HistoriqueScore
from ..auth import get_current_user
from typing import List
from ..schemas.response import ScoreHistoryResponse

router = APIRouter()

@router.get("/history/{dossier_id}", response_model=List[ScoreHistoryResponse])
async def get_history(dossier_id: int, db: Session = Depends(get_db), current_user: dict = Depends(get_current_user)):
    entries = db.query(HistoriqueScore).filter(
        HistoriqueScore.dossier_id == dossier_id
    ).order_by(HistoriqueScore.created_at.desc()).all()
    
    return [
        ScoreHistoryResponse(
            id=entry.id,
            dossier_id=entry.dossier_id,
            score=float(entry.score),
            probabilite_recouvrement=float(entry.probabilite_recouvrement),
            classe_risque=entry.classe_risque,
            recommandation=entry.recommandation,
            modele_version=entry.modele_version or "unknown",
            facteurs_principaux=entry.facteurs_principaux or [],
            created_at=entry.created_at
        ) for entry in entries
    ]
