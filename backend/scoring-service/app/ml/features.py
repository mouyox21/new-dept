import numpy as np
from ..schemas.request import ScoringRequest

FEATURES = [
    'ratio_provision_solde',        # montant_provision / solde
    'ratio_garantie_solde',         # valeur_garanties / solde
    'ratio_provision_initial',      # montant_provision / montant_initial
    'taux_echeances_impayees',      # echeances_impayees / nombre_echeances
    'log_solde',                    # log1p(solde)
    'log_provision',                # log1p(montant_provision)
    'taux_interet',
    'delai_premier_impaye_jours',
    'nombre_contacts_precedents',
    'nombre_promesses_non_tenues',
    'taux_promesses_tenues',        # 1 - (promesses_non_tenues / max(contacts,1))
    'anciennete_client_jours',
    'nombre_reclamations',
    'is_personne_morale',           # 0/1
    'has_garantie',                 # 0/1
]

FEATURE_LABELS_FR = {
    'ratio_provision_solde': 'Ratio provision/solde',
    'ratio_garantie_solde': 'Couverture par garanties',
    'ratio_provision_initial': 'Ratio provision/montant initial',
    'taux_echeances_impayees': "Taux d'échéances impayées",
    'log_solde': 'Solde restant dû (Log)',
    'log_provision': 'Provision constituée (Log)',
    'taux_interet': "Taux d'intérêt",
    'delai_premier_impaye_jours': "Ancienneté du premier impayé (jours)",
    'nombre_contacts_precedents': 'Nombre de contacts précédents',
    'nombre_promesses_non_tenues': 'Promesses de paiement non tenues',
    'taux_promesses_tenues': 'Taux de promesses tenues',
    'anciennete_client_jours': 'Ancienneté du client (jours)',
    'nombre_reclamations': 'Nombre de réclamations',
    'is_personne_morale': 'Type de personne (Morale)',
    'has_garantie': 'Présence de garantie',
}

def extract_features(req: ScoringRequest) -> np.ndarray:
    ratio_provision_solde = req.montant_provision / req.solde if req.solde > 0 else 0.0
    ratio_garantie_solde = req.valeur_garanties / req.solde if req.solde > 0 else 0.0
    ratio_provision_initial = req.montant_provision / req.montant_initial if req.montant_initial > 0 else 0.0
    taux_echeances_impayees = req.echeances_impayees / req.nombre_echeances if req.nombre_echeances > 0 else 0.0
    
    log_solde = np.log1p(req.solde)
    log_provision = np.log1p(req.montant_provision)
    
    contacts = max(req.nombre_contacts_precedents, 1)
    taux_promesses_tenues = max(1.0 - (req.nombre_promesses_non_tenues / contacts), 0.0)
    
    is_personne_morale = 1.0 if req.type_personne == 'MORALE' else 0.0
    has_garantie = 1.0 if (req.valeur_garanties > 0 or req.type_garantie_principale != 'AUCUNE') else 0.0
    
    row = [
        ratio_provision_solde,
        ratio_garantie_solde,
        ratio_provision_initial,
        taux_echeances_impayees,
        log_solde,
        log_provision,
        req.taux_interet,
        float(req.delai_premier_impaye_jours),
        float(req.nombre_contacts_precedents),
        float(req.nombre_promesses_non_tenues),
        taux_promesses_tenues,
        float(req.anciennete_client_jours),
        float(req.nombre_reclamations),
        is_personne_morale,
        has_garantie
    ]
    
    # Return 2D array: shape (1, 15)
    return np.array([row], dtype=np.float32)
