-- REFERENTIEL
CREATE TABLE referentiel_mgmt.entite (
  id BIGSERIAL PRIMARY KEY,
  code VARCHAR(20) UNIQUE NOT NULL,
  libelle VARCHAR(100) NOT NULL,
  created_at TIMESTAMP DEFAULT NOW()
);

CREATE TABLE referentiel_mgmt.agence (
  id BIGSERIAL PRIMARY KEY,
  code VARCHAR(20) UNIQUE NOT NULL,
  libelle VARCHAR(100) NOT NULL,
  entite_id BIGINT REFERENCES referentiel_mgmt.entite(id),
  created_at TIMESTAMP DEFAULT NOW()
);

CREATE TABLE referentiel_mgmt.devise (
  id BIGSERIAL PRIMARY KEY,
  code VARCHAR(10) UNIQUE NOT NULL,
  libelle VARCHAR(50) NOT NULL,
  symbole VARCHAR(5)
);

CREATE TABLE referentiel_mgmt.type_clientele (
  id BIGSERIAL PRIMARY KEY,
  code VARCHAR(20) UNIQUE NOT NULL,
  libelle VARCHAR(100) NOT NULL
);

-- CLIENT (JOINED inheritance pattern)
CREATE TABLE client_mgmt.personne (
  id BIGSERIAL PRIMARY KEY,
  reference VARCHAR(50) UNIQUE NOT NULL,
  type_personne VARCHAR(20) NOT NULL CHECK (type_personne IN ('PHYSIQUE','MORALE')),
  telephone VARCHAR(20),
  email VARCHAR(150),
  adresse TEXT,
  ville VARCHAR(100),
  code_postal VARCHAR(20),
  agence_id BIGINT REFERENCES referentiel_mgmt.agence(id),
  type_clientele_id BIGINT REFERENCES referentiel_mgmt.type_clientele(id),
  created_at TIMESTAMP DEFAULT NOW(),
  updated_at TIMESTAMP DEFAULT NOW()
);

CREATE TABLE client_mgmt.personne_physique (
  id BIGINT PRIMARY KEY REFERENCES client_mgmt.personne(id) ON DELETE CASCADE,
  nom VARCHAR(100) NOT NULL,
  prenom VARCHAR(100) NOT NULL,
  cin VARCHAR(20) UNIQUE NOT NULL,
  date_naissance DATE,
  sexe VARCHAR(10) CHECK (sexe IN ('M','F')),
  situation_familiale VARCHAR(30),
  profession VARCHAR(100),
  revenu_mensuel DECIMAL(15,2),
  charges_mensuelles DECIMAL(15,2)
);

CREATE TABLE client_mgmt.personne_morale (
  id BIGINT PRIMARY KEY REFERENCES client_mgmt.personne(id) ON DELETE CASCADE,
  raison_sociale VARCHAR(200) NOT NULL,
  forme_juridique VARCHAR(50),
  ice VARCHAR(50) UNIQUE,
  rc VARCHAR(50) UNIQUE NOT NULL,
  nif VARCHAR(50),
  dirigeant VARCHAR(200),
  nom_contact VARCHAR(100),
  telephone_contact VARCHAR(20),
  capital_social DECIMAL(15,2),
  date_creation DATE
);

-- DOSSIER
CREATE TABLE dossier_mgmt.segment (
  id BIGSERIAL PRIMARY KEY,
  code VARCHAR(10) UNIQUE NOT NULL,
  libelle VARCHAR(100) NOT NULL,
  description TEXT,
  criteres JSONB,
  couleur VARCHAR(20),
  ordre INT NOT NULL,
  actif BOOLEAN DEFAULT TRUE
);

CREATE TABLE dossier_mgmt.dossier (
  id BIGSERIAL PRIMARY KEY,
  numero VARCHAR(30) UNIQUE NOT NULL,
  personne_id BIGINT NOT NULL REFERENCES client_mgmt.personne(id),
  agence_id BIGINT REFERENCES referentiel_mgmt.agence(id),
  segment_id BIGINT REFERENCES dossier_mgmt.segment(id),
  
  -- Financier
  solde DECIMAL(15,2) NOT NULL DEFAULT 0,
  montant_provision DECIMAL(15,2) DEFAULT 0,
  montant_initial DECIMAL(15,2),
  categorie VARCHAR(50),
  
  -- Statut
  statut VARCHAR(30) NOT NULL DEFAULT 'NOUVEAU'
    CHECK (statut IN ('NOUVEAU','EN_COURS','SUSPENDU','CLOTURE')),
  
  -- Scoring ML
  score DECIMAL(5,2),
  classe_risque VARCHAR(20)
    CHECK (classe_risque IN ('FAIBLE','MODERE','ELEVE','CRITIQUE')),
  recommandation VARCHAR(50),
  score_updated_at TIMESTAMP,
  score_modele_version VARCHAR(20),
  
  -- Workflow Flowable
  workflow_process_id VARCHAR(100) UNIQUE,
  workflow_etape VARCHAR(50)
    CHECK (workflow_etape IN
      ('AFFECTATION','CONTACT_CLIENT','NEGOCIATION',
       'ACCORD','CONTENTIEUX','SURVEILLANCE','CLOTURE')),
  workflow_sla_deadline TIMESTAMP,
  workflow_sla_breach BOOLEAN DEFAULT FALSE,
  
  -- Dates
  date_entree DATE NOT NULL DEFAULT CURRENT_DATE,
  date_cloture DATE,
  
  -- Audit
  created_by VARCHAR(100),
  updated_by VARCHAR(100),
  created_at TIMESTAMP DEFAULT NOW(),
  updated_at TIMESTAMP DEFAULT NOW()
);

CREATE INDEX idx_dossier_segment ON dossier_mgmt.dossier(segment_id);
CREATE INDEX idx_dossier_statut ON dossier_mgmt.dossier(statut);
CREATE INDEX idx_dossier_score ON dossier_mgmt.dossier(score);
CREATE INDEX idx_dossier_personne ON dossier_mgmt.dossier(personne_id);

CREATE TABLE dossier_mgmt.credit (
  id BIGSERIAL PRIMARY KEY,
  dossier_id BIGINT NOT NULL REFERENCES dossier_mgmt.dossier(id) ON DELETE CASCADE,
  numero_contrat VARCHAR(50) UNIQUE NOT NULL,
  montant_finance DECIMAL(15,2) NOT NULL,
  solde_debiteur DECIMAL(15,2) NOT NULL DEFAULT 0,
  taux_interet DECIMAL(5,2),
  duree_mois INT,
  nombre_echeances INT,
  echeances_impayees INT DEFAULT 0,
  delai_premier_impaye_jours INT DEFAULT 0,
  montant_echeance DECIMAL(15,2),
  date_octroi DATE,
  date_premiere_echeance DATE,
  date_echeance_finale DATE,
  type_credit VARCHAR(50),
  statut VARCHAR(30) DEFAULT 'ACTIF',
  devise_id BIGINT REFERENCES referentiel_mgmt.devise(id),
  created_at TIMESTAMP DEFAULT NOW()
);

CREATE TABLE dossier_mgmt.garantie (
  id BIGSERIAL PRIMARY KEY,
  dossier_id BIGINT NOT NULL REFERENCES dossier_mgmt.dossier(id) ON DELETE CASCADE,
  type_garantie VARCHAR(50) NOT NULL,
  description TEXT,
  montant DECIMAL(15,2) NOT NULL,
  devise_id BIGINT REFERENCES referentiel_mgmt.devise(id),
  date_constitution DATE,
  date_expiration DATE,
  statut VARCHAR(30) DEFAULT 'ACTIVE'
    CHECK (statut IN ('ACTIVE','EXPIREE','LEVEE')),
  mainlevee BOOLEAN DEFAULT FALSE,
  date_mainlevee DATE,
  valeur_estimee DECIMAL(15,2) NOT NULL DEFAULT 0,
  valeur_realisable DECIMAL(15,2),
  created_at TIMESTAMP DEFAULT NOW()
);

CREATE TABLE dossier_mgmt.piece_jointe (
  id BIGSERIAL PRIMARY KEY,
  dossier_id BIGINT NOT NULL REFERENCES dossier_mgmt.dossier(id) ON DELETE CASCADE,
  personne_id BIGINT REFERENCES client_mgmt.personne(id),
  type_document VARCHAR(50) NOT NULL,
  nom_fichier VARCHAR(200) NOT NULL,
  minio_bucket VARCHAR(100) NOT NULL DEFAULT 'debt-collector-docs',
  minio_path VARCHAR(500) NOT NULL,
  taille_octets BIGINT,
  content_type VARCHAR(100),
  uploaded_by VARCHAR(100),
  created_at TIMESTAMP DEFAULT NOW()
);

-- OPS
CREATE TABLE ops_mgmt.agent (
  id BIGSERIAL PRIMARY KEY,
  keycloak_id VARCHAR(100) UNIQUE NOT NULL,
  nom VARCHAR(100) NOT NULL,
  prenom VARCHAR(100) NOT NULL,
  email VARCHAR(150) UNIQUE NOT NULL,
  telephone VARCHAR(20),
  role VARCHAR(20) DEFAULT 'AGENT'
    CHECK (role IN ('ADMIN','AGENT','SUPERVISEUR')),
  agence_id BIGINT REFERENCES referentiel_mgmt.agence(id),
  actif BOOLEAN DEFAULT TRUE,
  created_at TIMESTAMP DEFAULT NOW(),
  updated_at TIMESTAMP DEFAULT NOW()
);

CREATE TABLE ops_mgmt.portfolio (
  id BIGSERIAL PRIMARY KEY,
  dossier_id BIGINT NOT NULL REFERENCES dossier_mgmt.dossier(id),
  agent_id BIGINT NOT NULL REFERENCES ops_mgmt.agent(id),
  statut_affectation VARCHAR(30) DEFAULT 'ACTIF'
    CHECK (statut_affectation IN ('ACTIF','TRANSFERE','CLOTURE')),
  date_affectation TIMESTAMP DEFAULT NOW(),
  date_fin TIMESTAMP,
  notes TEXT,
  UNIQUE(dossier_id, agent_id, statut_affectation)
);

CREATE TABLE ops_mgmt.evenement (
  id BIGSERIAL PRIMARY KEY,
  dossier_id BIGINT NOT NULL REFERENCES dossier_mgmt.dossier(id) ON DELETE CASCADE,
  type_evenement VARCHAR(30) NOT NULL,
  date_evenement TIMESTAMP DEFAULT NOW(),
  cree_par VARCHAR(50) DEFAULT 'SYSTEM',
  description TEXT,
  statut_action VARCHAR(20) NOT NULL,
  resultat VARCHAR(255),
  date_prochaine_action TIMESTAMP
);

-- WORKFLOW
CREATE TABLE workflow_mgmt.sla_config (
  id SERIAL PRIMARY KEY,
  etape VARCHAR(100) UNIQUE NOT NULL,
  delai_heures INT NOT NULL,
  delai_alerte_heures INT,
  action_escalade VARCHAR(200),
  actif BOOLEAN DEFAULT TRUE
);

CREATE TABLE workflow_mgmt.historique_etapes (
  id BIGSERIAL PRIMARY KEY,
  dossier_id BIGINT NOT NULL REFERENCES dossier_mgmt.dossier(id),
  flowable_task_id VARCHAR(100),
  etape VARCHAR(100) NOT NULL,
  statut VARCHAR(50),
  resultat VARCHAR(100),
  agent_id BIGINT REFERENCES ops_mgmt.agent(id),
  commentaire TEXT,
  sla_deadline TIMESTAMP,
  sla_respecte BOOLEAN,
  debut_at TIMESTAMP NOT NULL DEFAULT NOW(),
  fin_at TIMESTAMP
);

-- SCORING
CREATE TABLE scoring_mgmt.historique_scores (
  id BIGSERIAL PRIMARY KEY,
  dossier_id BIGINT NOT NULL REFERENCES dossier_mgmt.dossier(id),
  score DECIMAL(5,2) NOT NULL,
  probabilite_recouvrement DECIMAL(5,4),
  classe_risque VARCHAR(20) NOT NULL,
  recommandation VARCHAR(50),
  modele_version VARCHAR(20),
  features_snapshot JSONB,
  facteurs_principaux JSONB,
  scored_by VARCHAR(50) DEFAULT 'AUTO',
  created_at TIMESTAMP DEFAULT NOW()
);

-- RECLAMATION
CREATE TABLE reclamation_mgmt.reclamation (
  id BIGSERIAL PRIMARY KEY,
  dossier_id BIGINT NOT NULL REFERENCES dossier_mgmt.dossier(id) ON DELETE CASCADE,
  numero_reclamation VARCHAR(50) UNIQUE NOT NULL,
  objet VARCHAR(150) NOT NULL,
  description TEXT NOT NULL,
  statut VARCHAR(20) NOT NULL DEFAULT 'OUVERT',
  priorite VARCHAR(15) NOT NULL DEFAULT 'MOYENNE',
  date_creation TIMESTAMP DEFAULT NOW(),
  date_resolution TIMESTAMP,
  cloture_par VARCHAR(50)
);

CREATE TABLE reclamation_mgmt.commentaire_reclamation (
  id BIGSERIAL PRIMARY KEY,
  reclamation_id BIGINT NOT NULL REFERENCES reclamation_mgmt.reclamation(id) ON DELETE CASCADE,
  auteur VARCHAR(50) NOT NULL,
  message TEXT NOT NULL,
  cree_le TIMESTAMP DEFAULT NOW()
);

CREATE TABLE reclamation_mgmt.historique_reclamation (
  id BIGSERIAL PRIMARY KEY,
  reclamation_id BIGINT NOT NULL REFERENCES reclamation_mgmt.reclamation(id) ON DELETE CASCADE,
  statut_precedent VARCHAR(20),
  statut_nouveau VARCHAR(20) NOT NULL,
  modifie_par VARCHAR(50) NOT NULL,
  modifie_le TIMESTAMP DEFAULT NOW(),
  commentaire_action VARCHAR(255)
);

CREATE TABLE reclamation_mgmt.notification (
  id BIGSERIAL PRIMARY KEY,
  username VARCHAR(50) NOT NULL,
  message VARCHAR(255) NOT NULL,
  lu BOOLEAN DEFAULT FALSE,
  envoye_le TIMESTAMP DEFAULT NOW()
);

-- AUDIT
CREATE TABLE audit_mgmt.audit_log (
  id BIGSERIAL PRIMARY KEY,
  entite VARCHAR(100) NOT NULL,
  entite_id BIGINT,
  action VARCHAR(50) NOT NULL
    CHECK (action IN ('CREATE','UPDATE','DELETE','VIEW','EXPORT')),
  ancien_etat JSONB,
  nouvel_etat JSONB,
  champs_modifies TEXT[],
  effectue_par VARCHAR(100) NOT NULL,
  ip_address VARCHAR(50),
  user_agent TEXT,
  created_at TIMESTAMP DEFAULT NOW()
);

CREATE INDEX idx_audit_entite ON audit_mgmt.audit_log(entite, entite_id);
CREATE INDEX idx_audit_date ON audit_mgmt.audit_log(created_at DESC);
