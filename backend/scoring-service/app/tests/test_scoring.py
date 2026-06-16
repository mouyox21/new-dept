import pytest
from ..routes.predict import classify_risk, get_recommandation, build_top_factors
from ..schemas.request import ScoringRequest
import numpy as np

def test_classify_risk():
    assert classify_risk(75.0) == "FAIBLE"
    assert classify_risk(70.0) == "FAIBLE"
    assert classify_risk(50.0) == "MODERE"
    assert classify_risk(45.0) == "MODERE"
    assert classify_risk(30.0) == "ELEVE"
    assert classify_risk(25.0) == "ELEVE"
    assert classify_risk(15.0) == "CRITIQUE"
    assert classify_risk(0.0) == "CRITIQUE"

def test_get_recommandation():
    req = ScoringRequest(dossier_id=1, solde=100.0, montant_provision=10.0, type_personne='PHYSIQUE')
    
    rec, detail = get_recommandation(80.0, req)
    assert rec == "SURVEILLANCE"
    assert "suivi" in detail.lower()

    rec, detail = get_recommandation(50.0, req)
    assert rec == "NEGOCIATION_PLAN"
    assert "étalement" in detail.lower()

    rec, detail = get_recommandation(30.0, req)
    assert rec == "CONTACT_IMMEDIAT"
    assert "prioritaire" in detail.lower()

    rec, detail = get_recommandation(10.0, req)
    assert rec == "PROCEDURE_JUDICIAIRE"
    assert "judiciaire" in detail.lower()

def test_build_top_factors():
    # 15 features in FEATURES
    shap_values = np.zeros((1, 15, 2))
    # Let's set some impacts for class 1
    shap_values[0, 0, 1] = 0.5   # ratio_provision_solde
    shap_values[0, 1, 1] = -0.3  # ratio_garantie_solde
    shap_values[0, 4, 1] = 0.8   # log_solde
    
    features = np.zeros((1, 15))
    features[0][0] = 0.2
    features[0][1] = 0.5
    features[0][4] = 6.9
    
    req = ScoringRequest(dossier_id=1, solde=1000.0, montant_provision=200.0, type_personne='PHYSIQUE')
    
    factors = build_top_factors(shap_values, features, req, n=3)
    
    assert len(factors) == 3
    # Sorted by absolute impact descending: log_solde (0.8), ratio_provision_solde (0.5), ratio_garantie_solde (-0.3)
    assert factors[0]["feature"] == "log_solde"
    assert factors[0]["direction"] == "positif"
    assert factors[0]["valeur"] == 6.9
    
    assert factors[1]["feature"] == "ratio_provision_solde"
    assert factors[1]["direction"] == "positif"
    
    assert factors[2]["feature"] == "ratio_garantie_solde"
    assert factors[2]["direction"] == "negatif"
