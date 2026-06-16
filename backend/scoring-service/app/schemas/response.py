from pydantic import BaseModel
from typing import Any, List
from datetime import datetime

class FacteurPrincipal(BaseModel):
    feature: str
    feature_label: str    # Human-readable French label
    impact: float         # SHAP value
    valeur: Any
    direction: str        # 'positif' | 'negatif'

class ScoringResponse(BaseModel):
    dossier_id: int
    score: float                        # 0-100
    probabilite_recouvrement: float     # 0.0-1.0
    classe_risque: str
    recommandation: str
    recommandation_detail: str          # Explanation in French
    facteurs_principaux: List[FacteurPrincipal]
    confiance: float                    # Model confidence 0-1
    modele_version: str
    scored_at: datetime

class ScoreHistoryResponse(BaseModel):
    id: int
    dossier_id: int
    score: float
    probabilite_recouvrement: float
    classe_risque: str
    recommandation: str
    modele_version: str
    facteurs_principaux: List[FacteurPrincipal]
    created_at: datetime

    class Config:
        from_attributes = True

class ScoreDistributionEntry(BaseModel):
    range_label: str # e.g. "0-10", "10-20", etc.
    count: int
    percentage: float
