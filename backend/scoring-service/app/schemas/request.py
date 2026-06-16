from pydantic import BaseModel, Field
from typing import Optional

class ScoringRequest(BaseModel):
    dossier_id: int
    solde: float = Field(..., ge=0)
    montant_provision: float = Field(..., ge=0)
    montant_initial: float = Field(default=0, ge=0)
    taux_interet: float = Field(default=0, ge=0, le=100)
    nombre_echeances: int = Field(default=1, ge=1)
    echeances_impayees: int = Field(default=0, ge=0)
    delai_premier_impaye_jours: int = Field(default=0, ge=0)
    nombre_contacts_precedents: int = Field(default=0, ge=0)
    nombre_promesses_non_tenues: int = Field(default=0, ge=0)
    valeur_garanties: float = Field(default=0, ge=0)
    type_garantie_principale: str = Field(default='AUCUNE')
    type_personne: str = Field(..., pattern='^(PHYSIQUE|MORALE)$')
    anciennete_client_jours: int = Field(default=0, ge=0)
    nombre_reclamations: int = Field(default=0, ge=0)
    segment_code: Optional[str] = None
