import pytest
import numpy as np
from ..schemas.request import ScoringRequest
from ..ml.features import extract_features

def test_extract_features_shape():
    req = ScoringRequest(
        dossier_id=1,
        solde=1000.0,
        montant_provision=200.0,
        montant_initial=1200.0,
        taux_interet=5.5,
        nombre_echeances=12,
        echeances_impayees=3,
        delai_premier_impaye_jours=90,
        nombre_contacts_precedents=5,
        nombre_promesses_non_tenues=2,
        valeur_garanties=500.0,
        type_garantie_principale='HYPOTHEQUE',
        type_personne='PHYSIQUE',
        anciennete_client_jours=365,
        nombre_reclamations=1
    )
    
    feats = extract_features(req)
    assert feats.shape == (1, 15)
    
    # Check specific ratios
    # ratio_provision_solde = 200 / 1000 = 0.2
    assert pytest.approx(feats[0][0]) == 0.2
    
    # ratio_garantie_solde = 500 / 1000 = 0.5
    assert pytest.approx(feats[0][1]) == 0.5
    
    # ratio_provision_initial = 200 / 1200 = 0.1667
    assert pytest.approx(feats[0][2]) == 200.0 / 1200.0
    
    # taux_echeances_impayees = 3 / 12 = 0.25
    assert pytest.approx(feats[0][3]) == 0.25
    
    # is_personne_morale should be 0 for PHYSIQUE
    assert feats[0][13] == 0.0
    
    # has_garantie should be 1
    assert feats[0][14] == 1.0

def test_extract_features_zero_division():
    req = ScoringRequest(
        dossier_id=2,
        solde=0.0,
        montant_provision=0.0,
        montant_initial=0.0,
        type_personne='MORALE'
    )
    feats = extract_features(req)
    assert feats.shape == (1, 15)
    # Check no NaN values are present
    assert not np.isnan(feats).any()
    # Ratios should be 0.0
    assert feats[0][0] == 0.0
    assert feats[0][1] == 0.0
    # is_personne_morale should be 1
    assert feats[0][13] == 1.0
