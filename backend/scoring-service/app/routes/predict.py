from fastapi import APIRouter, Depends, HTTPException, status
from sqlalchemy.orm import Session
from datetime import datetime
import json
import logging
import numpy as np

from ..schemas.request import ScoringRequest
from ..schemas.response import ScoringResponse, FacteurPrincipal
from ..database import get_db
from ..ml.features import extract_features, FEATURES, FEATURE_LABELS_FR
from ..ml.model import get_model
from ..ml.explainer import get_explainer
from ..models import HistoriqueScore
from ..auth import get_current_user

router = APIRouter()
logger = logging.getLogger(__name__)

def build_top_factors(shap_values, features, request: ScoringRequest, n: int = 5) -> list:
    # Handle SHAP output shapes
    if isinstance(shap_values, list):
        sv = shap_values[1][0] if len(shap_values) > 1 else shap_values[0][0]
    elif len(shap_values.shape) == 3:
        sv = shap_values[0, :, 1] if shap_values.shape[2] > 1 else shap_values[0, :, 0]
    elif len(shap_values.shape) == 2:
        sv = shap_values[0]
    else:
        sv = shap_values

    factors = []
    for i, feat_name in enumerate(FEATURES):
        impact = float(sv[i])
        val = float(features[0][i])
        
        # Determine direction
        # Positive impact on recovery means it helps recover (reduces risk / improves score).
        # We will label it positive/negative depending on impact value.
        direction = "positif" if impact > 0 else "negatif"
        
        factors.append({
            "feature": feat_name,
            "feature_label": FEATURE_LABELS_FR.get(feat_name, feat_name),
            "impact": impact,
            "valeur": val,
            "direction": direction
        })

    # Sort by absolute impact descending
    factors.sort(key=lambda x: abs(x["impact"]), reverse=True)
    return factors[:n]

def classify_risk(score: float) -> str:
    if score >= 70: return "FAIBLE"
    if score >= 45: return "MODERE"
    if score >= 25: return "ELEVE"
    return "CRITIQUE"

def get_recommandation(score: float, req: ScoringRequest) -> tuple[str, str]:
    if score >= 70:
        return ("SURVEILLANCE",
                "Dossier à faible risque. Maintenir un suivi périodique mensuel.")
    if score >= 45:
        return ("NEGOCIATION_PLAN",
                "Probabilité de recouvrement modérée. Proposer un plan d'étalement.")
    if score >= 25:
        return ("CONTACT_IMMEDIAT",
                "Risque élevé. Contact client prioritaire sous 48h requis.")
    return ("PROCEDURE_JUDICIAIRE",
            "Risque critique. Envisager une procédure judiciaire ou cession de créance.")

def compute_confidence(model, features) -> float:
    try:
        proba = float(model.predict_proba(features)[0][1])
        # Confidence is high if proba is close to 0 or 1
        return float(2.0 * abs(proba - 0.5))
    except Exception:
        return 0.85

def get_model_version() -> str:
    return "v1.0.0"

@router.post("/predict", response_model=ScoringResponse)
async def predict(request: ScoringRequest, db: Session = Depends(get_db), current_user: dict = Depends(get_current_user)):
    try:
        features = extract_features(request)
        model = get_model()
        
        # Predict probability
        proba = float(model.predict_proba(features)[0][1])
        score = round(proba * 100, 1)

        # SHAP explanation
        explainer = get_explainer()
        shap_values = explainer.shap_values(features)
        top_factors = build_top_factors(shap_values, features, request, n=5)

        # Risk Classification and Recommendations
        classe_risque = classify_risk(score)
        recommandation, detail = get_recommandation(score, request)
        confiance = compute_confidence(model, features)
        model_ver = get_model_version()

        # Build feature snapshot dictionary
        features_snapshot = {
            "solde": request.solde,
            "montant_provision": request.montant_provision,
            "montant_initial": request.montant_initial,
            "taux_interet": request.taux_interet,
            "nombre_echeances": request.nombre_echeances,
            "echeances_impayees": request.echeances_impayees,
            "delai_premier_impaye_jours": request.delai_premier_impaye_jours,
            "nombre_contacts_precedents": request.nombre_contacts_precedents,
            "nombre_promesses_non_tenues": request.nombre_promesses_non_tenues,
            "valeur_garanties": request.valeur_garanties,
            "type_garantie_principale": request.type_garantie_principale,
            "type_personne": request.type_personne,
            "anciennete_client_jours": request.anciennete_client_jours,
            "nombre_reclamations": request.nombre_reclamations,
            "segment_code": request.segment_code
        }

        # Persist score to DB
        try:
            history_entry = HistoriqueScore(
                dossier_id=request.dossier_id,
                score=score,
                probabilite_recouvrement=proba,
                classe_risque=classe_risque,
                recommandation=recommandation,
                modele_version=model_ver,
                features_snapshot=features_snapshot,
                facteurs_principaux=top_factors,
                scored_by="AUTO"
            )
            db.add(history_entry)
            db.commit()
        except Exception as db_err:
            db.rollback()
            logger.error(f"Failed to log score to database: {str(db_err)}")
            # Don't fail the API request if database logging fails during early phase

        return ScoringResponse(
            dossier_id=request.dossier_id,
            score=score,
            probabilite_recouvrement=round(proba, 4),
            classe_risque=classe_risque,
            recommandation=recommandation,
            recommandation_detail=detail,
            facteurs_principaux=[FacteurPrincipal(**f) for f in top_factors],
            confiance=round(confiance, 3),
            modele_version=model_ver,
            scored_at=datetime.now()
        )
    except Exception as e:
        logger.error(f"Error executing prediction: {str(e)}")
        raise HTTPException(
            status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
            detail=f"Prediction error: {str(e)}"
        )
