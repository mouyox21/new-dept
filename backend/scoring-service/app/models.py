from sqlalchemy import Column, Integer, BigInteger, Numeric, String, DateTime, JSON
from sqlalchemy.sql import func
from .database import Base

class HistoriqueScore(Base):
    __tablename__ = "historique_scores"
    __table_args__ = {"schema": "scoring_mgmt"}

    id = Column(BigInteger, primary_key=True, index=True)
    dossier_id = Column(BigInteger, nullable=False)
    score = Column(Numeric(5, 2), nullable=False)
    probabilite_recouvrement = Column(Numeric(5, 4))
    classe_risque = Column(String(20), nullable=False)
    recommandation = Column(String(50))
    modele_version = Column(String(20))
    features_snapshot = Column(JSON)
    facteurs_principaux = Column(JSON)
    scored_by = Column(String(50), default="AUTO")
    created_at = Column(DateTime, server_default=func.now())
