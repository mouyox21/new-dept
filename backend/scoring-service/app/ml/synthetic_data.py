import pandas as pd
import numpy as np

def generate_synthetic_data(n_samples: int = 2000) -> pd.DataFrame:
    np.random.seed(42)
    dossier_ids = np.arange(1, n_samples + 1)
    solde = np.random.exponential(scale=150000, size=n_samples) + 5000
    montant_initial = solde * np.random.uniform(1.0, 1.5, size=n_samples)
    montant_provision = solde * np.random.uniform(0.0, 0.4, size=n_samples)
    
    valeur_garanties = np.zeros(n_samples)
    has_gar_mask = np.random.rand(n_samples) > 0.4
    valeur_garanties[has_gar_mask] = solde[has_gar_mask] * np.random.uniform(0.5, 1.3, size=has_gar_mask.sum())
    
    taux_interet = np.random.uniform(2.0, 12.0, size=n_samples)
    nombre_echeances = np.random.randint(12, 120, size=n_samples)
    echeances_impayees = np.random.randint(1, 24, size=n_samples)
    delai_premier_impaye_jours = echeances_impayees * 30 + np.random.randint(0, 30, size=n_samples)
    
    nombre_contacts_precedents = np.random.randint(0, 15, size=n_samples)
    nombre_promesses_non_tenues = np.array([np.random.randint(0, c + 1) if c > 0 else 0 for c in nombre_contacts_precedents])
    
    anciennete_client_jours = np.random.randint(90, 3650, size=n_samples)
    nombre_reclamations = np.random.poisson(lam=0.5, size=n_samples)
    
    type_personne = np.random.choice(['PHYSIQUE', 'MORALE'], size=n_samples, p=[0.7, 0.3])
    
    # Probability simulation logic
    ratio_provision_solde = montant_provision / solde
    ratio_garantie_solde = valeur_garanties / solde
    taux_echeances_impayees = echeances_impayees / nombre_echeances
    taux_promesses_tenues = 1.0 - (nombre_promesses_non_tenues / np.maximum(nombre_contacts_precedents, 1))
    
    is_morale = (type_personne == 'MORALE').astype(float)
    
    logit = (
        2.5 * ratio_garantie_solde
        + 1.8 * ratio_provision_solde
        + 2.8 * taux_promesses_tenues
        + 0.6 * (anciennete_client_jours / 365.0)
        - 3.2 * taux_echeances_impayees
        - 1.8 * (nombre_promesses_non_tenues / 5.0)
        - 1.2 * (delai_premier_impaye_jours / 365.0)
        - 0.6 * nombre_reclamations
        + 0.3 * is_morale
        - 0.4
    )
    
    proba = 1.0 / (1.0 + np.exp(-logit))
    recouvrement_success = (np.random.rand(n_samples) < proba).astype(int)
    
    df = pd.DataFrame({
        'dossier_id': dossier_ids,
        'solde': solde,
        'montant_provision': montant_provision,
        'montant_initial': montant_initial,
        'taux_interet': taux_interet,
        'nombre_echeances': nombre_echeances,
        'echeances_impayees': echeances_impayees,
        'delai_premier_impaye_jours': delai_premier_impaye_jours,
        'nombre_contacts_precedents': nombre_contacts_precedents,
        'nombre_promesses_non_tenues': nombre_promesses_non_tenues,
        'valeur_garanties': valeur_garanties,
        'type_garantie_principale': np.where(has_gar_mask, 'HYPOTHEQUE', 'AUCUNE'),
        'type_personne': type_personne,
        'anciennete_client_jours': anciennete_client_jours,
        'nombre_reclamations': nombre_reclamations,
        'recouvrement_success': recouvrement_success
    })
    return df
