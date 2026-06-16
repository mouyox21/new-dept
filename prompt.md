You are an expert fullstack architect. Build a complete production-ready 
prototype of "Debt Collector", a debt recovery management platform for 
financial institutions. Use EXACTLY the stack specified below — no 
substitutions.

═══════════════════════════════════════════════════════════════
PART 1 — MONOREPO STRUCTURE
═══════════════════════════════════════════════════════════════

debt-collector/
├── .env.example
├── .gitignore
├── docker-compose.yml
├── nginx/
│   └── nginx.conf
├── scripts/
│   ├── init.sh
│   ├── seed-keycloak.sh
│   └── train-model.sh
├── backend/
│   ├── bff-core/              # Spring Boot 3.3 / Java 21
│   ├── batch-service/         # Spring Batch 5 / Java 21
│   └── scoring-service/       # Python 3.11 / FastAPI
└── frontend/
    └── dc-app/                # Angular 18

═══════════════════════════════════════════════════════════════
PART 2 — DOCKER COMPOSE
═══════════════════════════════════════════════════════════════

version: '3.9'
services:

  postgres:
    image: postgres:16-alpine
    environment:
      POSTGRES_DB: debt_collector
      POSTGRES_USER: ${DB_USER}
      POSTGRES_PASSWORD: ${DB_PASSWORD}
    ports: ["5432:5432"]
    volumes:
      - postgres_data:/var/lib/postgresql/data
      - ./backend/bff-core/src/main/resources/db/migration:/docker-entrypoint-initdb.d
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U ${DB_USER}"]
      interval: 10s

  redis:
    image: redis:7-alpine
    ports: ["6379:6379"]
    command: redis-server --maxmemory 256mb --maxmemory-policy allkeys-lru

  vault:
    image: hashicorp/vault:1.17
    environment:
      VAULT_DEV_ROOT_TOKEN_ID: ${VAULT_TOKEN}
      VAULT_DEV_LISTEN_ADDRESS: 0.0.0.0:8200
    ports: ["8200:8200"]
    cap_add: [IPC_LOCK]

  keycloak:
    image: quay.io/keycloak/keycloak:24.0.0
    environment:
      KEYCLOAK_ADMIN: admin
      KEYCLOAK_ADMIN_PASSWORD: ${KC_ADMIN_PASSWORD}
      KC_DB: postgres
      KC_DB_URL: jdbc:postgresql://postgres:5432/debt_collector
      KC_DB_USERNAME: ${DB_USER}
      KC_DB_PASSWORD: ${DB_PASSWORD}
    command: start-dev
    ports: ["8080:8080"]
    depends_on:
      postgres:
        condition: service_healthy

  minio:
    image: minio/minio:latest
    command: server /data --console-address ":9001"
    environment:
      MINIO_ROOT_USER: ${MINIO_USER}
      MINIO_ROOT_PASSWORD: ${MINIO_PASSWORD}
    ports: ["9000:9000", "9001:9001"]
    volumes: [minio_data:/data]

  mlflow:
    image: ghcr.io/mlflow/mlflow:v2.13.0
    command: mlflow server --host 0.0.0.0 --port 5000
      --backend-store-uri postgresql://${DB_USER}:${DB_PASSWORD}@postgres/debt_collector
      --default-artifact-root s3://mlflow-artifacts
    environment:
      MLFLOW_S3_ENDPOINT_URL: http://minio:9000
      AWS_ACCESS_KEY_ID: ${MINIO_USER}
      AWS_SECRET_ACCESS_KEY: ${MINIO_PASSWORD}
    ports: ["5000:5000"]
    depends_on:
      postgres:
        condition: service_healthy

  bff-core:
    build:
      context: ./backend/bff-core
      dockerfile: Dockerfile
    ports: ["9090:9090"]
    environment:
      DB_HOST: postgres
      DB_USER: ${DB_USER}
      DB_PASSWORD: ${DB_PASSWORD}
      REDIS_HOST: redis
      KC_ISSUER_URI: http://keycloak:8080/realms/debt-collector
      MINIO_ENDPOINT: http://minio:9000
      MINIO_USER: ${MINIO_USER}
      MINIO_PASSWORD: ${MINIO_PASSWORD}
      SCORING_SERVICE_URL: http://scoring-service:8000
      VAULT_URI: http://vault:8200
      VAULT_TOKEN: ${VAULT_TOKEN}
    depends_on:
      postgres:
        condition: service_healthy

  batch-service:
    build:
      context: ./backend/batch-service
      dockerfile: Dockerfile
    ports: ["9091:9091"]
    environment:
      DB_HOST: postgres
      DB_USER: ${DB_USER}
      DB_PASSWORD: ${DB_PASSWORD}
      REDIS_HOST: redis
      SCORING_SERVICE_URL: http://scoring-service:8000
    depends_on:
      postgres:
        condition: service_healthy

  scoring-service:
    build:
      context: ./backend/scoring-service
      dockerfile: Dockerfile
    ports: ["8000:8000"]
    environment:
      DB_HOST: postgres
      DB_USER: ${DB_USER}
      DB_PASSWORD: ${DB_PASSWORD}
      MLFLOW_TRACKING_URI: http://mlflow:5000
      MLFLOW_S3_ENDPOINT_URL: http://minio:9000
      AWS_ACCESS_KEY_ID: ${MINIO_USER}
      AWS_SECRET_ACCESS_KEY: ${MINIO_PASSWORD}
    depends_on:
      postgres:
        condition: service_healthy

  frontend:
    build:
      context: ./frontend/dc-app
      dockerfile: Dockerfile
    ports: ["4200:80"]

  nginx:
    image: nginx:1.26-alpine
    ports: ["80:80"]
    volumes: [./nginx/nginx.conf:/etc/nginx/nginx.conf:ro]
    depends_on: [frontend, bff-core, scoring-service]

volumes:
  postgres_data:
  minio_data:

═══════════════════════════════════════════════════════════════
PART 3 — NGINX CONFIG
═══════════════════════════════════════════════════════════════

Create nginx/nginx.conf:

events { worker_connections 1024; }
http {
  gzip on;
  gzip_types text/plain application/json application/javascript text/css;
  
  upstream bff    { server bff-core:9090; }
  upstream scoring { server scoring-service:8000; }

  server {
    listen 80;

    # Security headers
    add_header X-Frame-Options DENY;
    add_header X-Content-Type-Options nosniff;
    add_header X-XSS-Protection "1; mode=block";

    # Angular SPA
    location / {
      proxy_pass http://frontend:80;
      try_files $uri $uri/ /index.html;
    }

    # BFF API
    location /api/ {
      proxy_pass http://bff/;
      proxy_set_header Authorization $http_authorization;
      proxy_set_header X-Real-IP $remote_addr;
    }

    # Scoring API
    location /scoring/ {
      proxy_pass http://scoring/api/;
      proxy_set_header Authorization $http_authorization;
    }

    # WebSocket
    location /ws {
      proxy_pass http://bff/ws;
      proxy_http_version 1.1;
      proxy_set_header Upgrade $http_upgrade;
      proxy_set_header Connection "upgrade";
    }

    # Static assets cache
    location ~* \.(js|css|png|jpg|svg|woff2)$ {
      proxy_pass http://frontend:80;
      expires 30d;
      add_header Cache-Control "public, immutable";
    }
  }
}

═══════════════════════════════════════════════════════════════
PART 4 — DATABASE SCHEMA (Flyway migrations)
═══════════════════════════════════════════════════════════════

Create: backend/bff-core/src/main/resources/db/migration/V1__schemas.sql

-- Create all schemas
CREATE SCHEMA IF NOT EXISTS client_mgmt;
CREATE SCHEMA IF NOT EXISTS dossier_mgmt;
CREATE SCHEMA IF NOT EXISTS ops_mgmt;
CREATE SCHEMA IF NOT EXISTS scoring_mgmt;
CREATE SCHEMA IF NOT EXISTS workflow_mgmt;
CREATE SCHEMA IF NOT EXISTS reclamation_mgmt;
CREATE SCHEMA IF NOT EXISTS referentiel_mgmt;
CREATE SCHEMA IF NOT EXISTS audit_mgmt;

Create: V2__tables.sql

-- REFERENTIEL
CREATE TABLE referentiel_mgmt.entite (
  id SERIAL PRIMARY KEY,
  code VARCHAR(20) UNIQUE NOT NULL,
  libelle VARCHAR(100) NOT NULL,
  created_at TIMESTAMP DEFAULT NOW()
);

CREATE TABLE referentiel_mgmt.agence (
  id SERIAL PRIMARY KEY,
  code VARCHAR(20) UNIQUE NOT NULL,
  libelle VARCHAR(100) NOT NULL,
  entite_id INT REFERENCES referentiel_mgmt.entite(id),
  created_at TIMESTAMP DEFAULT NOW()
);

CREATE TABLE referentiel_mgmt.devise (
  id SERIAL PRIMARY KEY,
  code VARCHAR(10) UNIQUE NOT NULL,
  libelle VARCHAR(50) NOT NULL,
  symbole VARCHAR(5)
);

CREATE TABLE referentiel_mgmt.type_clientele (
  id SERIAL PRIMARY KEY,
  code VARCHAR(20) UNIQUE NOT NULL,
  libelle VARCHAR(100) NOT NULL
);

-- CLIENT (JOINED inheritance pattern)
CREATE TABLE client_mgmt.personne (
  id BIGSERIAL PRIMARY KEY,
  type_personne VARCHAR(20) NOT NULL CHECK (type_personne IN ('PHYSIQUE','MORALE')),
  telephone VARCHAR(20),
  email VARCHAR(150),
  adresse TEXT,
  ville VARCHAR(100),
  code_postal VARCHAR(20),
  agence_id INT REFERENCES referentiel_mgmt.agence(id),
  type_clientele_id INT REFERENCES referentiel_mgmt.type_clientele(id),
  created_at TIMESTAMP DEFAULT NOW(),
  updated_at TIMESTAMP DEFAULT NOW()
);

CREATE TABLE client_mgmt.personne_physique (
  id BIGINT PRIMARY KEY REFERENCES client_mgmt.personne(id) ON DELETE CASCADE,
  nom VARCHAR(100) NOT NULL,
  prenom VARCHAR(100) NOT NULL,
  cin VARCHAR(20) UNIQUE,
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
  rc VARCHAR(50),
  if_number VARCHAR(50),
  dirigeant VARCHAR(200),
  capital_social DECIMAL(15,2),
  date_creation DATE
);

-- DOSSIER
CREATE TABLE dossier_mgmt.segment (
  id SERIAL PRIMARY KEY,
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
  agence_id INT REFERENCES referentiel_mgmt.agence(id),
  segment_id INT REFERENCES dossier_mgmt.segment(id),
  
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
  taux_interet DECIMAL(5,2),
  duree_mois INT,
  nombre_echeances INT,
  echeances_impayees INT DEFAULT 0,
  montant_echeance DECIMAL(15,2),
  date_octroi DATE,
  date_premiere_echeance DATE,
  date_echeance_finale DATE,
  type_credit VARCHAR(50),
  statut VARCHAR(30) DEFAULT 'ACTIF',
  created_at TIMESTAMP DEFAULT NOW()
);

CREATE TABLE dossier_mgmt.garantie (
  id BIGSERIAL PRIMARY KEY,
  dossier_id BIGINT NOT NULL REFERENCES dossier_mgmt.dossier(id) ON DELETE CASCADE,
  type_garantie VARCHAR(50) NOT NULL,
  description TEXT,
  montant DECIMAL(15,2) NOT NULL,
  devise_id INT REFERENCES referentiel_mgmt.devise(id),
  date_constitution DATE,
  date_expiration DATE,
  statut VARCHAR(30) DEFAULT 'ACTIVE'
    CHECK (statut IN ('ACTIVE','EXPIREE','LEVEE')),
  mainlevee BOOLEAN DEFAULT FALSE,
  date_mainlevee DATE,
  valeur_realisable DECIMAL(15,2),
  created_at TIMESTAMP DEFAULT NOW()
);

CREATE TABLE dossier_mgmt.piece_jointe (
  id BIGSERIAL PRIMARY KEY,
  dossier_id BIGINT REFERENCES dossier_mgmt.dossier(id),
  personne_id BIGINT REFERENCES client_mgmt.personne(id),
  type_document VARCHAR(50) NOT NULL,
  nom_fichier VARCHAR(200) NOT NULL,
  minio_bucket VARCHAR(100) NOT NULL DEFAULT 'debt-collector-docs',
  minio_key VARCHAR(500) NOT NULL,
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
  agence_id INT REFERENCES referentiel_mgmt.agence(id),
  actif BOOLEAN DEFAULT TRUE,
  created_at TIMESTAMP DEFAULT NOW()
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

CREATE TABLE ops_mgmt.event (
  id BIGSERIAL PRIMARY KEY,
  portfolio_id BIGINT REFERENCES ops_mgmt.portfolio(id),
  dossier_id BIGINT REFERENCES dossier_mgmt.dossier(id),
  titre VARCHAR(200) NOT NULL,
  description TEXT,
  date_debut TIMESTAMP NOT NULL,
  date_fin TIMESTAMP,
  type_event VARCHAR(50)
    CHECK (type_event IN ('APPEL','VISITE','AUDIENCE','ECHEANCE','AUTRE')),
  lieu VARCHAR(200),
  statut VARCHAR(20) DEFAULT 'PLANIFIE',
  created_by VARCHAR(100),
  created_at TIMESTAMP DEFAULT NOW()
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
  reference VARCHAR(30) UNIQUE NOT NULL,
  dossier_id BIGINT REFERENCES dossier_mgmt.dossier(id),
  personne_id BIGINT REFERENCES client_mgmt.personne(id),
  titre VARCHAR(200) NOT NULL,
  description TEXT NOT NULL,
  categorie VARCHAR(50) NOT NULL
    CHECK (categorie IN ('PAIEMENT','DOCUMENT','SERVICE','PROCEDURE','AUTRE')),
  priorite VARCHAR(20) DEFAULT 'MOYENNE'
    CHECK (priorite IN ('BASSE','MOYENNE','HAUTE','CRITIQUE')),
  statut VARCHAR(30) DEFAULT 'NOUVELLE'
    CHECK (statut IN ('NOUVELLE','EN_TRAITEMENT','EN_ATTENTE','RESOLUE','REJETEE')),
  agent_id BIGINT REFERENCES ops_mgmt.agent(id),
  canal VARCHAR(30) DEFAULT 'SYSTEME',
  date_resolution_prevue DATE,
  resolved_at TIMESTAMP,
  created_by VARCHAR(100),
  created_at TIMESTAMP DEFAULT NOW(),
  updated_at TIMESTAMP DEFAULT NOW()
);

CREATE TABLE reclamation_mgmt.commentaire (
  id BIGSERIAL PRIMARY KEY,
  reclamation_id BIGINT NOT NULL
    REFERENCES reclamation_mgmt.reclamation(id) ON DELETE CASCADE,
  auteur VARCHAR(100) NOT NULL,
  auteur_role VARCHAR(20),
  contenu TEXT NOT NULL,
  interne BOOLEAN DEFAULT FALSE,
  created_at TIMESTAMP DEFAULT NOW()
);

CREATE TABLE reclamation_mgmt.historique_reclamation (
  id BIGSERIAL PRIMARY KEY,
  reclamation_id BIGINT NOT NULL
    REFERENCES reclamation_mgmt.reclamation(id),
  action VARCHAR(100) NOT NULL,
  ancien_statut VARCHAR(30),
  nouveau_statut VARCHAR(30),
  details JSONB,
  effectue_par VARCHAR(100),
  created_at TIMESTAMP DEFAULT NOW()
);

CREATE TABLE reclamation_mgmt.notification (
  id BIGSERIAL PRIMARY KEY,
  destinataire_id BIGINT REFERENCES ops_mgmt.agent(id),
  destinataire_keycloak_id VARCHAR(100),
  type VARCHAR(50) NOT NULL,
  titre VARCHAR(200) NOT NULL,
  message TEXT NOT NULL,
  lue BOOLEAN DEFAULT FALSE,
  lue_at TIMESTAMP,
  reference_id BIGINT,
  reference_type VARCHAR(50),
  lien VARCHAR(300),
  created_at TIMESTAMP DEFAULT NOW()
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

Create: V3__seed.sql (données initiales)

INSERT INTO referentiel_mgmt.entite (code, libelle)
VALUES ('ENT001','Direction Centrale Recouvrement'),
       ('ENT002','Direction Régionale Nord'),
       ('ENT003','Direction Régionale Sud');

INSERT INTO referentiel_mgmt.agence (code, libelle, entite_id)
VALUES ('AG001','Agence Casablanca Centre',1),
       ('AG002','Agence Casablanca Ouest',1),
       ('AG003','Agence Rabat Hassan',2),
       ('AG004','Agence Rabat Agdal',2),
       ('AG005','Agence Marrakech Guéliz',3),
       ('AG006','Agence Fès Médina',3);

INSERT INTO referentiel_mgmt.devise (code, libelle, symbole)
VALUES ('MAD','Dirham Marocain','DH'),
       ('EUR','Euro','€'),
       ('USD','Dollar Américain','$');

INSERT INTO referentiel_mgmt.type_clientele (code, libelle)
VALUES ('PART','Particulier'),
       ('PRO','Professionnel'),
       ('ENT','Entreprise'),
       ('TPE','Très Petite Entreprise');

INSERT INTO dossier_mgmt.segment (code, libelle, description, couleur, ordre)
VALUES
  ('A','Segment A','Créances > 500 000 MAD — priorité maximale','#E63946',1),
  ('B','Segment B','Créances 100 000 - 500 000 MAD','#F4A261',2),
  ('C','Segment C','Créances 20 000 - 100 000 MAD','#2E86AB',3),
  ('D','Segment D','Créances < 20 000 MAD','#6B7280',4);

INSERT INTO workflow_mgmt.sla_config
  (etape, delai_heures, delai_alerte_heures, action_escalade)
VALUES
  ('AFFECTATION',    24,  18,  'Alerte superviseur — dossier non affecté'),
  ('CONTACT_CLIENT', 48,  36,  'Relance automatique — 3ème tentative'),
  ('NEGOCIATION',    72,  54,  'Escalade responsable juridique'),
  ('ACCORD',         96,  72,  'Notification direction recouvrement'),
  ('CONTENTIEUX',   168, 120,  'Transfert équipe juridique externe');

═══════════════════════════════════════════════════════════════
PART 5 — BFF-CORE (Spring Boot 3.3 / Java 21)
═══════════════════════════════════════════════════════════════

### pom.xml — Java 21, Spring Boot 3.3.x

<properties>
  <java.version>21</java.version>
  <spring-boot.version>3.3.2</spring-boot.version>
  <flowable.version>7.0.1</flowable.version>
  <drools.version>9.44.0.Final</drools.version>
</properties>

Dependencies:
- spring-boot-starter-web
- spring-boot-starter-data-jpa
- spring-boot-starter-security
- spring-boot-starter-oauth2-resource-server
- spring-boot-starter-websocket
- spring-boot-starter-mail
- spring-boot-starter-actuator
- spring-boot-starter-validation
- spring-boot-starter-data-redis
- spring-boot-starter-cache
- flowable-spring-boot-starter (7.0.1)
- drools-core + drools-compiler (9.44.0.Final)
- kie-spring (9.44.0.Final)
- postgresql (runtime)
- flyway-core + flyway-database-postgresql
- aws-java-sdk-s3 (1.12.x — MinIO compatible)
- modelmapper (3.2.0)
- lombok (1.18.32)
- springdoc-openapi-starter-webmvc-ui (2.5.0)
- spring-cloud-starter-vault-config (3.1.x)
- testcontainers (1.19.x) — test scope
- junit-jupiter — test scope
- mockito-core — test scope

### application.yml

server:
  port: 9090
  servlet:
    context-path: /

spring:
  application:
    name: bff-core

  datasource:
    url: jdbc:postgresql://${DB_HOST:localhost}:5432/debt_collector
    username: ${DB_USER}
    password: ${DB_PASSWORD}
    hikari:
      maximum-pool-size: 20
      minimum-idle: 5

  jpa:
    hibernate:
      ddl-auto: validate
    properties:
      hibernate:
        default_schema: dossier_mgmt
        format_sql: false
    show-sql: false
    open-in-view: false

  flyway:
    enabled: true
    locations: classpath:db/migration
    schemas: [dossier_mgmt, client_mgmt, ops_mgmt,
              scoring_mgmt, workflow_mgmt, reclamation_mgmt,
              referentiel_mgmt, audit_mgmt]

  security:
    oauth2:
      resourceserver:
        jwt:
          issuer-uri: ${KC_ISSUER_URI}
          jwk-set-uri: ${KC_ISSUER_URI}/protocol/openid-connect/certs

  data:
    redis:
      host: ${REDIS_HOST:localhost}
      port: 6379
      timeout: 2s

  cache:
    type: redis
    redis:
      time-to-live: 30m

  websocket:
    message-size-limit: 65536

  mail:
    host: ${MAIL_HOST:localhost}
    port: ${MAIL_PORT:587}
    username: ${MAIL_USER:}
    password: ${MAIL_PASSWORD:}
    properties:
      mail.smtp.auth: true
      mail.smtp.starttls.enable: true

minio:
  endpoint: ${MINIO_ENDPOINT:http://localhost:9000}
  access-key: ${MINIO_USER}
  secret-key: ${MINIO_PASSWORD}
  bucket: debt-collector-docs

scoring:
  service:
    url: ${SCORING_SERVICE_URL:http://localhost:8000}
    timeout: 10s

flowable:
  database-schema-update: true
  history-level: full
  async-executor-activate: true

management:
  endpoints:
    web:
      exposure:
        include: health,info,metrics,prometheus
  metrics:
    export:
      prometheus:
        enabled: true

### Package structure

com.debtcollector.bff/
├── BffCoreApplication.java
│   (enable: @EnableCaching, @EnableScheduling, @EnableAsync)
├── config/
│   ├── SecurityConfig.java
│   ├── CorsConfig.java
│   ├── RedisConfig.java
│   ├── MinioConfig.java
│   ├── FlowableConfig.java
│   ├── DroolsConfig.java
│   ├── WebSocketConfig.java
│   ├── RestTemplateConfig.java
│   └── OpenApiConfig.java
├── shared/
│   ├── dto/
│   │   ├── ApiResponse.java
│   │   └── PageResponse.java
│   ├── exception/
│   │   ├── GlobalExceptionHandler.java
│   │   ├── ResourceNotFoundException.java
│   │   ├── BusinessException.java
│   │   └── ScoringServiceException.java
│   ├── audit/
│   │   ├── AuditableEntity.java      # @MappedSuperclass with created/updated
│   │   └── AuditEntityListener.java  # @EntityListeners auto-save to audit_log
│   ├── security/
│   │   ├── SecurityUtils.java        # getCurrentUser(), hasRole()
│   │   └── UserContext.java          # Thread-local user info from JWT
│   └── mapper/
│       └── MapperConfig.java         # ModelMapper beans
└── module/
    ├── referentiel/
    │   ├── entity/ Agence, Devise, Entite, TypeClientele
    │   ├── repository/
    │   ├── service/ interface + impl
    │   ├── dto/
    │   └── controller/ AgenceController, DeviseController,
    │                   EntiteController, TypeClienteleController
    │
    ├── client/
    │   ├── entity/
    │   │   ├── Personne.java         # @Inheritance(JOINED), @DiscriminatorColumn
    │   │   ├── PersonnePhysique.java # @DiscriminatorValue("PHYSIQUE")
    │   │   └── PersonneMorale.java   # @DiscriminatorValue("MORALE")
    │   ├── repository/
    │   │   ├── PersonneRepository.java
    │   │   ├── PersonnePhysiqueRepository.java
    │   │   └── PersonneMoraleRepository.java
    │   ├── service/
    │   │   ├── IClientService.java
    │   │   └── ClientServiceImpl.java
    │   ├── dto/
    │   │   ├── PersonneDto.java
    │   │   ├── PersonnePhysiqueDto.java
    │   │   └── PersonneMoraleDto.java
    │   └── controller/ ClientController.java
    │
    ├── dossier/
    │   ├── entity/ Dossier, Credit, Garantie, PieceJointe, Segment
    │   ├── repository/
    │   ├── service/
    │   │   ├── IDossierService.java
    │   │   ├── DossierServiceImpl.java
    │   │   ├── ICreditService.java
    │   │   ├── CreditServiceImpl.java
    │   │   ├── IGarantieService.java
    │   │   ├── GarantieServiceImpl.java
    │   │   └── IPieceJointeService.java  # MinIO integration
    │   ├── dto/
    │   └── controller/ DossierController, CreditController,
    │                   GarantieController, PieceJointeController,
    │                   SegmentController
    │
    ├── portfolio/
    │   ├── entity/ Agent, Portfolio, Event
    │   ├── repository/
    │   ├── service/ IPortfolioService, IEventService
    │   ├── dto/
    │   └── controller/ PortfolioController, EventController, AgentController
    │
    ├── workflow/
    │   ├── entity/ HistoriqueEtape, SlaConfig
    │   ├── repository/
    │   ├── service/
    │   │   ├── IWorkflowService.java
    │   │   └── WorkflowServiceImpl.java  # Flowable RuntimeService + TaskService
    │   ├── delegate/                      # JavaDelegate implementations
    │   │   ├── ScoringDelegate.java       # Calls scoring-service on process start
    │   │   ├── AssignAgentDelegate.java   # Auto-assigns agent based on workload
    │   │   ├── SlaTimerDelegate.java      # Triggered on SLA boundary events
    │   │   ├── EscaladeDelegate.java      # Sends escalation notification
    │   │   └── NotificationDelegate.java  # WebSocket + email notification
    │   ├── dto/ WorkflowStateDto, AdvanceWorkflowDto, WorkflowListDto
    │   └── controller/ WorkflowController.java
    │
    ├── scoring/
    │   ├── entity/ HistoriqueScore
    │   ├── repository/ HistoriqueScoreRepository
    │   ├── client/
    │   │   └── ScoringServiceClient.java  # RestTemplate with timeout + retry
    │   ├── service/
    │   │   ├── IScoringService.java
    │   │   └── ScoringServiceImpl.java
    │   ├── dto/
    │   │   ├── ScoringRequestDto.java     # Features sent to Python
    │   │   ├── ScoringResponseDto.java    # Score + explanation received
    │   │   └── ScoreDistributionDto.java  # Aggregated for charts
    │   └── controller/ ScoringController.java
    │
    ├── reclamation/
    │   ├── entity/ Reclamation, Commentaire,
    │   │           HistoriqueReclamation, Notification
    │   ├── repository/
    │   ├── service/
    │   │   ├── IReclamationService.java
    │   │   ├── ReclamationServiceImpl.java
    │   │   └── NotificationService.java   # WebSocket push + email
    │   ├── dto/
    │   └── controller/ ReclamationController, NotificationController
    │
    └── analytics/
        ├── dto/ KpiGlobalDto, AgentPerformanceDto,
        │        EvolutionMensuelleDto, SegmentStatsDto
        ├── service/
        │   ├── IAnalyticsService.java
        │   └── AnalyticsServiceImpl.java  # Native SQL aggregations + @Cacheable
        └── controller/ AnalyticsController.java

### SecurityConfig.java — implement fully

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

  @Bean
  public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
    http
      .csrf(AbstractHttpConfigurer::disable)
      .cors(cors -> cors.configurationSource(corsConfigurationSource()))
      .sessionManagement(sm ->
        sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
      .authorizeHttpRequests(auth -> auth
        .requestMatchers("/actuator/health", "/actuator/info").permitAll()
        .requestMatchers("/v3/api-docs/**", "/swagger-ui/**").permitAll()
        .requestMatchers("/ws/**").permitAll()
        .requestMatchers(HttpMethod.GET, "/api/referentiel/**").authenticated()
        .requestMatchers("/api/admin/**").hasRole("ADMIN")
        .anyRequest().authenticated()
      )
      .oauth2ResourceServer(oauth2 -> oauth2
        .jwt(jwt -> jwt.jwtAuthenticationConverter(keycloakConverter()))
      );
    return http.build();
  }

  @Bean
  public JwtAuthenticationConverter keycloakConverter() {
    JwtGrantedAuthoritiesConverter conv = new JwtGrantedAuthoritiesConverter();
    // Extract roles from Keycloak's realm_access.roles claim
    conv.setAuthoritiesClaimName("realm_access.roles");
    conv.setAuthorityPrefix("ROLE_");
    JwtAuthenticationConverter jwtConverter = new JwtAuthenticationConverter();
    jwtConverter.setJwtGrantedAuthoritiesConverter(conv);
    return jwtConverter;
  }

  @Bean
  public CorsConfigurationSource corsConfigurationSource() {
    CorsConfiguration config = new CorsConfiguration();
    config.setAllowedOrigins(List.of(
      "http://localhost:4200",
      "${FRONTEND_URL:http://localhost}"
    ));
    config.setAllowedMethods(List.of("GET","POST","PUT","PATCH","DELETE","OPTIONS"));
    config.setAllowedHeaders(List.of("Authorization","Content-Type","X-Requested-With"));
    config.setAllowCredentials(true);
    config.setMaxAge(3600L);
    UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/**", config);
    return source;
  }
}

### REST endpoints — implement all of these

DossierController /api/dossiers:
  GET    /                    Paginated list (filter: segment,statut,score,agentId,search,dateDebut,dateFin)
  GET    /{id}                Full detail (includes credits, garanties, workflow state)
  POST   /                    Create + auto-trigger workflow + request initial score
  PUT    /{id}                Update
  PATCH  /{id}/statut         Change status (with audit)
  DELETE /{id}                ADMIN only, soft delete
  GET    /{id}/historique     Full audit trail from audit_log
  GET    /{id}/timeline       Workflow history steps

WorkflowController /api/workflow:
  POST   /dossiers/{id}/start    Start Flowable process instance
  GET    /dossiers/{id}/state    Current step + SLA remaining + history
  POST   /dossiers/{id}/advance  Complete current task with result + note
  POST   /dossiers/{id}/escalate Manual escalation with reason
  GET    /active                 All active workflows (filter by agent, etape, slaStatus)
  GET    /sla-breaches           Dossiers with exceeded SLA
  GET    /stats                  Workflow statistics by step

ScoringController /api/scoring:
  POST   /dossiers/{id}/score    Request fresh score (sync call to Python service)
  GET    /dossiers/{id}/history  Score history with factors
  GET    /dossiers/{id}/explain  Latest score explanation (SHAP factors)
  GET    /distribution           Score distribution for charts (cached 1h)
  POST   /batch                  ADMIN: trigger batch rescoring (delegates to batch-service)

AnalyticsController /api/analytics:
  GET    /kpis                   Main KPIs (totals, rates, deltas vs last month)
  GET    /dossiers-par-segment   Count and amount by segment
  GET    /evolution-mensuelle    12-month series (dossiers created, montant recouvré)
  GET    /performance-agents     Agent performance table
  GET    /reclamations-stats     Reclamation stats by status/category/priority
  GET    /scoring-distribution   Score distribution for analytics page

All controllers:
- Return ApiResponse<T> wrapper
- Use @PreAuthorize for role checks
- Add @Operation (Swagger) annotations
- Log in French with SLF4J

### Flowable BPMN process

Create: src/main/resources/processes/recouvrement.bpmn20.xml

Model this complete process in valid BPMN 2.0 XML:

Start → ServiceTask "Calcul score initial" (ScoringDelegate)
→ ExclusiveGateway "Orientation par score"
  [score < 30]  → UserTask "Affectation prioritaire" (candidateGroup: ADMIN)
  [30-70]       → ServiceTask "Affectation auto agent" (AssignAgentDelegate)
                  → UserTask "Contact client" (SLA: BoundaryTimerEvent 48h)
  [> 70]        → UserTask "Surveillance" (SLA: 168h)

UserTask "Contact client"
→ BoundaryTimerEvent (48h) → ServiceTask "Escalade" (EscaladeDelegate)
→ ExclusiveGateway "Résultat contact"
  [accord]      → UserTask "Plan de remboursement" (SLA: 72h)
                  → UserTask "Suivi des paiements"
                  → EndEvent "Accord"
  [refus]       → UserTask "Mise en contentieux"
                  → UserTask "Procédure judiciaire"
                  → EndEvent "Contentieux"
  [injoignable] → UserTask "Relance" (max 3 loops via boundary counter)
                  → back to "Contact client"

All UserTasks include: assignee variable, dueDate (SLA), form fields for result

### Drools rules — enriched

Create: src/main/resources/rules/segmentation.drl

Rules to implement (at minimum 8 rules):
1. Segment A si provision > 500 000
2. Segment B si provision 100 000 - 500 000
3. Segment C si provision 20 000 - 100 000
4. Segment D si provision < 20 000
5. Catégorie PRIORITAIRE si echeances_impayees > 6
6. Catégorie ANCIEN si delai_depuis_entree > 365 jours
7. Upgrade de segment si garantie/solde ratio < 0.2
8. Flag CRITIQUE si score < 30 AND provision > 200 000

═══════════════════════════════════════════════════════════════
PART 6 — SCORING SERVICE (Python 3.11 / FastAPI)
═══════════════════════════════════════════════════════════════

### requirements.txt

fastapi==0.111.0
uvicorn[standard]==0.30.0
pydantic==2.7.0
pydantic-settings==2.3.0
scikit-learn==1.5.0
xgboost==2.0.3
shap==0.45.0
mlflow==2.13.0
pandas==2.2.0
numpy==1.26.0
psycopg2-binary==2.9.9
sqlalchemy==2.0.30
alembic==1.13.0
python-jose[cryptography]==3.3.0
httpx==0.27.0
prometheus-fastapi-instrumentator==6.1.0

### Project structure

scoring-service/
├── Dockerfile
├── requirements.txt
├── app/
│   ├── main.py
│   ├── config.py              # pydantic-settings
│   ├── database.py            # SQLAlchemy engine + session
│   ├── auth.py                # JWT validation (reuse Keycloak public key)
│   ├── routes/
│   │   ├── predict.py         # POST /api/scoring/predict
│   │   ├── explain.py         # GET  /api/scoring/explain/{dossier_id}
│   │   ├── history.py         # GET  /api/scoring/history/{dossier_id}
│   │   ├── distribution.py    # GET  /api/scoring/distribution
│   │   ├── retrain.py         # POST /api/scoring/retrain (ADMIN)
│   │   └── health.py          # GET  /health
│   ├── ml/
│   │   ├── features.py        # Feature extraction + engineering
│   │   ├── model.py           # Model loading + singleton pattern
│   │   ├── trainer.py         # XGBoost training + MLflow tracking
│   │   ├── explainer.py       # SHAP explainer wrapper
│   │   └── synthetic_data.py  # 2000 realistic synthetic samples for initial training
│   └── schemas/
│       ├── request.py
│       └── response.py

### Implement fully:

schemas/request.py:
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

schemas/response.py:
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

ml/features.py:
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
  'taux_echeances_impayees': 'Taux d\'échéances impayées',
  'delai_premier_impaye_jours': 'Ancienneté du premier impayé',
  'nombre_promesses_non_tenues': 'Promesses non tenues',
  ...
}

def extract_features(req: ScoringRequest) -> np.ndarray:
  # Implement all feature calculations with safe division (avoid /0)
  # Return 2D numpy array shape (1, len(FEATURES))

ml/synthetic_data.py:
# Generate 2000 realistic samples
# Dossiers with:
#   - High garantie coverage → higher success probability
#   - Many missed promises → lower success
#   - Long delay since first missed payment → lower success
#   - Morale entities → slightly different distribution
#   - Various segment codes affecting base probability
# Label: recouvrement_success (0/1)
# Return pandas DataFrame

ml/trainer.py:
# 1. Generate or load data
# 2. Feature engineering
# 3. Train/test split 80/20, stratified
# 4. XGBoost classifier with params:
#    n_estimators=200, max_depth=6, learning_rate=0.05,
#    subsample=0.8, colsample_bytree=0.8, eval_metric='auc'
# 5. 5-fold cross-validation → log mean AUC to MLflow
# 6. Train on full train set
# 7. Evaluate on test set → log accuracy, AUC, precision, recall, F1
# 8. Save model with mlflow.xgboost.log_model()
# 9. Register in MLflow Model Registry as "debt-collector-scoring"
# 10. Save SHAP explainer (TreeExplainer)

routes/predict.py:
@router.post("/predict", response_model=ScoringResponse)
async def predict(request: ScoringRequest, db=Depends(get_db)):
  features = extract_features(request)
  model = get_model()
  proba = float(model.predict_proba(features)[0][1])
  score = round(proba * 100, 1)

  # SHAP explanation
  shap_values = get_explainer().shap_values(features)
  top_factors = build_top_factors(shap_values, features, request, n=5)

  classe_risque = classify_risk(score)
  recommandation, detail = get_recommandation(score, request)
  confiance = compute_confidence(model, features)

  # Persist to DB
  await save_history(db, request.dossier_id, score, proba,
                     classe_risque, recommandation, top_factors)

  return ScoringResponse(
    dossier_id=request.dossier_id,
    score=score,
    probabilite_recouvrement=round(proba, 4),
    classe_risque=classe_risque,
    recommandation=recommandation,
    recommandation_detail=detail,
    facteurs_principaux=top_factors,
    confiance=round(confiance, 3),
    modele_version=get_model_version(),
    scored_at=datetime.now()
  )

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

═══════════════════════════════════════════════════════════════
PART 7 — BATCH SERVICE (Spring Boot 3.3 / Java 21)
═══════════════════════════════════════════════════════════════

Separate Spring Boot application on port 9091.
Shares the same PostgreSQL database.
Communicates with scoring-service via REST.
Publishes events to Redis Pub/Sub.

Jobs to implement:

1. SegmentationJob
   - ItemReader: JPA reader — all NOUVEAU/EN_COURS dossiers
   - ItemProcessor: DroolsSegmentationProcessor
     (inject KieSession, fire rules, return updated Dossier)
   - ItemWriter: JPA writer — batch update segment_id + categorie
   - After completion: publish "SEGMENTATION_COMPLETE" to Redis
   - Expose: POST /api/batch/segmentation/start

2. ScoringBatchJob
   - ItemReader: dossiers where score_updated_at IS NULL
     OR score_updated_at < NOW() - INTERVAL '7 days'
   - ItemProcessor: ScoringBatchProcessor
     (build ScoringRequest from dossier, call scoring-service,
      return HistoriqueScore entity)
   - ItemWriter: save scores + update dossier fields
   - Expose: POST /api/batch/scoring/start

3. SlaMonitorJob (scheduled every 15 minutes with @Scheduled)
   - Query all dossiers with workflow_sla_deadline < NOW()
     AND workflow_sla_breach = FALSE
   - For each: set sla_breach = true, send WebSocket notification,
     publish "SLA_BREACH:{dossierId}" to Redis
   - Expose: GET /api/batch/sla-monitor/status

BatchJobController:
  POST /api/batch/segmentation/start  → launch SegmentationJob
  POST /api/batch/scoring/start       → launch ScoringBatchJob
  GET  /api/batch/jobs                → list recent job executions
  GET  /api/batch/jobs/{executionId}  → job execution detail

═══════════════════════════════════════════════════════════════
PART 8 — FRONTEND (Angular 18)
═══════════════════════════════════════════════════════════════

### Setup commands

ng new dc-app --routing --style=scss --standalone=false
cd dc-app
npm install @angular/material@18 @angular/cdk@18
npm install @nebular/theme @nebular/eva-icons nebular-icons
npm install ngx-echarts echarts
npm install recharts           # For scoring distribution charts
npm install @fullcalendar/angular @fullcalendar/daygrid @fullcalendar/timegrid
npm install keycloak-angular keycloak-js
npm install ngx-toastr ng2-smart-table ngx-pagination ng2-pdf-viewer
npm install @stomp/stompjs sockjs-client
npm install bpmn-js            # BPMN viewer for workflow visualization
npm install @types/sockjs-client --save-dev

### Full app structure

src/app/
├── core/
│   ├── auth/
│   │   ├── keycloak.init.ts          # APP_INITIALIZER factory
│   │   ├── auth.guard.ts             # Keycloak isLoggedIn check
│   │   └── role.guard.ts             # Role-based route guard
│   ├── services/
│   │   ├── api.service.ts            # Typed base HTTP service
│   │   ├── dossier.service.ts
│   │   ├── client.service.ts
│   │   ├── workflow.service.ts
│   │   ├── scoring.service.ts
│   │   ├── reclamation.service.ts
│   │   ├── portfolio.service.ts
│   │   ├── analytics.service.ts
│   │   ├── referentiel.service.ts
│   │   ├── websocket.service.ts      # STOMP client, topics subscription
│   │   └── notification.service.ts  # Badge count, toast on push
│   ├── interceptors/
│   │   ├── auth.interceptor.ts       # Auto-inject Bearer token
│   │   └── error.interceptor.ts     # 401 → refresh, 403 → redirect
│   └── models/
│       ├── dossier.model.ts
│       ├── client.model.ts
│       ├── credit.model.ts
│       ├── garantie.model.ts
│       ├── workflow.model.ts
│       ├── scoring.model.ts
│       ├── reclamation.model.ts
│       ├── portfolio.model.ts
│       ├── agent.model.ts
│       ├── analytics.model.ts
│       └── api-response.model.ts    # Typed wrapper
├── shared/
│   ├── layout/
│   │   ├── main-layout/
│   │   ├── sidebar/                  # Nav grouped by section, role-aware
│   │   └── header/                  # Search, notifications bell, user menu
│   ├── components/
│   │   ├── score-gauge/             # SVG circular gauge, animated, color-coded
│   │   ├── workflow-stepper/        # Horizontal steps with SLA timer per step
│   │   ├── sla-timer/               # Countdown HH:MM:SS, color changes by urgency
│   │   ├── kpi-card/                # Metric + delta + sparkline
│   │   ├── confirm-dialog/          # Material dialog for destructive actions
│   │   ├── risk-badge/              # FAIBLE/MODERE/ELEVE/CRITIQUE colored badge
│   │   └── notification-panel/     # Slide-in panel, mark-all-read
│   └── pipes/
│       ├── currency-mad.pipe.ts     # Format number as "1 234 567,00 MAD"
│       ├── relative-time.pipe.ts   # "il y a 2h", "dans 30min"
│       └── risk-color.pipe.ts      # Map classe_risque to CSS color class
└── features/
    ├── auth/
    │   └── login/ (route: /login)
    ├── home/
    │   └── dashboard-home/ (route: /home)
    │       KPI cards + echarts line + donut + recent dossiers + mini-calendar
    ├── dossier/
    │   ├── dossier-list/ (route: /dossiers)
    │   └── dossier-detail/ (route: /dossiers/:id) — 6 tabs:
    │       Tab 1: Info générales + score-gauge + client info
    │       Tab 2: Crédits table
    │       Tab 3: Garanties table
    │       Tab 4: Workflow (stepper + SLA + history + action panel)
    │       Tab 5: Documents (upload zone + list)
    │       Tab 6: Historique (audit timeline)
    ├── client/
    │   └── client-list/ (route: /clients)
    │       Toggle Physiques/Morales, search, new client form
    ├── workflow/
    │   └── workflow-board/ (route: /workflow)
    │       Split: left list (SLA color-coded cards) +
    │              right panel (BPMN viewer + action form)
    ├── scoring/
    │   └── scoring-board/ (route: /scoring)
    │       Distribution chart + table + model info + retrain button
    ├── portfolio/
    │   └── portfolio-list/ (route: /portefeuilles)
    │       Agent cards grid + workload bar + portfolio drawer
    ├── reclamation/
    │   └── reclamation-kanban/ (route: /reclamations)
    │       CDK DragDrop Kanban 4 columns + detail side panel
    ├── analytics/
    │   └── analytics-dashboard/ (route: /analytics)
    │       KPI sparklines + 3 charts + agent performance table
    └── admin/ (ADMIN only)
        ├── segmentation/ (route: /admin/segmentation)
        └── referentiels/ (route: /admin/referentiels)

### Key components — implement fully

SCORE-GAUGE COMPONENT:
Input: @Input() score: number; @Input() classeRisque: string;
       @Input() recommandation: string; @Input() facteurs: FacteurPrincipal[];
- SVG arc from 0 to score/100 of full circle
- Animated fill on init (CSS transition)
- Color: score<30→'#E63946', 30-45→'#F4A261', 45-70→'#FFB700', >70→'#2DC653'
- Center text: large score number + classe_risque label
- Below arc: top 3 SHAP factors as horizontal bar chart
  (green=positive impact, red=negative impact)

WORKFLOW-STEPPER COMPONENT:
Input: @Input() currentEtape: string; @Input() history: HistoriqueEtape[];
       @Input() slaDeadline: Date; @Input() slaBreached: boolean;
- Horizontal steps: Affectation→Contact→Négociation→Accord/Contentieux→Clôture
- Completed: filled circle + check + primary color
- Current: pulsing CSS animation + current color
- Future: gray outlined
- Below current step: sla-timer component
- On mobile: vertical layout

SLA-TIMER COMPONENT:
Input: @Input() deadline: Date;
- Display: "J-2 · 18:30:45" (days + HH:MM:SS)
- Color transition: >50%→green, 20-50%→orange, <20%→red, 0%→flashing red
- @interval every second to update countdown
- Emits (slaBreached) event when countdown reaches 0

RECLAMATION-KANBAN COMPONENT:
- 4 CDK drop lists (NOUVELLE, EN_TRAITEMENT, EN_ATTENTE, RESOLUE)
- cdkDropList + cdkDrag on cards
- (cdkDropListDropped) → call reclamationService.updateStatut()
- Card: ID badge, client name, categorie chip, priorité dot, days-open counter
- Click → open detail side panel (Angular Material sidenav)

BPMN VIEWER (in workflow-board):
- Import bpmn-js viewer (read-only, no modeler)
- Fetch BPMN XML from GET /api/workflow/process-definition
- Highlight current active task (bpmnViewer.get('canvas').addMarker)
- Highlight completed tasks differently
- Show in right panel of workflow-board

WEBSOCKET SERVICE:
- Connect to ws://localhost/ws with SockJS
- Subscribe to:
  /user/{userId}/notifications   → NotificationService.push()
  /topic/sla-breach              → Show toast + update workflow list
  /topic/new-reclamation         → Update reclamation badge count
- Reconnect on disconnect with exponential backoff

### Routing with guards

const routes: Routes = [
  { path: 'login', component: LoginComponent },
  {
    path: '',
    component: MainLayoutComponent,
    canActivate: [AuthGuard],
    children: [
      { path: 'home',          loadChildren: () => import('./features/home/...')},
      { path: 'dossiers',      loadChildren: () => import('./features/dossier/...')},
      { path: 'clients',       loadChildren: () => import('./features/client/...')},
      { path: 'workflow',      loadChildren: () => import('./features/workflow/...')},
      { path: 'scoring',       loadChildren: () => import('./features/scoring/...')},
      { path: 'portefeuilles', loadChildren: () => import('./features/portfolio/...')},
      { path: 'reclamations',  loadChildren: () => import('./features/reclamation/...')},
      { path: 'analytics',     loadChildren: () => import('./features/analytics/...')},
      {
        path: 'admin',
        canActivate: [RoleGuard],
        data: { roles: ['ADMIN'] },
        loadChildren: () => import('./features/admin/...')
      },
    ]
  },
  { path: '**', redirectTo: 'home' }
];

### environment files

environment.ts:
export const environment = {
  production: false,
  apiUrl: 'http://localhost/api',
  scoringUrl: 'http://localhost/scoring',
  wsUrl: 'http://localhost/ws',
  keycloak: {
    url: 'http://localhost:8080',
    realm: 'debt-collector',
    clientId: 'dc-frontend'
  }
};

### Dockerfile (multi-stage)

FROM node:20-alpine AS build
WORKDIR /app
COPY package*.json ./
RUN npm ci
COPY . .
RUN npm run build -- --configuration=production

FROM nginx:1.26-alpine
COPY --from=build /app/dist/dc-app /usr/share/nginx/html
COPY nginx-spa.conf /etc/nginx/conf.d/default.conf
EXPOSE 80

═══════════════════════════════════════════════════════════════
PART 9 — DOCKERFILES
═══════════════════════════════════════════════════════════════

backend/bff-core/Dockerfile (multi-stage Java 21):
FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /app
COPY pom.xml mvnw ./
COPY .mvn .mvn
RUN ./mvnw dependency:go-offline -q
COPY src src
RUN ./mvnw package -DskipTests -q

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
EXPOSE 9090
ENTRYPOINT ["java", "-XX:+UseZGC", "-XX:+ZGenerational",
            "-Xmx512m", "-jar", "app.jar"]

backend/scoring-service/Dockerfile:
FROM python:3.11-slim
WORKDIR /app
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt
COPY app app
EXPOSE 8000
CMD ["uvicorn", "app.main:app", "--host", "0.0.0.0", "--port", "8000",
     "--workers", "2", "--access-log"]

═══════════════════════════════════════════════════════════════
PART 10 — TESTS
═══════════════════════════════════════════════════════════════

### Backend tests (JUnit 5 + Mockito + Testcontainers)

Create test classes for:

DossierServiceTest:
- testCreateDossier_triggersWorkflowAndScoring()
- testGetDossiers_withFilters_returnsCorrectPage()
- testChangerStatut_CLOTURE_setsDateCloture()
- testDeleteDossier_nonAdmin_throwsAccessDenied()

WorkflowServiceTest (mock Flowable):
- testStartWorkflow_createsProcessInstance()
- testAdvanceStep_completesCurrentTask()
- testEscalate_createsHistoryEntry()
- testGetSlaBreaches_returnsOnlyBreachedDossiers()

ScoringClientTest (mock RestTemplate):
- testPredict_successfulResponse_mapsCorrectly()
- testPredict_serviceDown_throwsScoringServiceException()
- testPredict_invalidResponse_throwsException()

DroolsSegmentationTest:
- testSegmentA_highProvision_getsSegmentA()
- testSegmentD_lowProvision_getsSegmentD()
- testPrioritary_manyMissedPayments_getsPriority()
- testCritical_lowScore_highProvision_getsCritical()

### Python tests (pytest + httpx)

test_features.py:
- test_extract_features_normal_case()
- test_extract_features_zero_solde_no_division_error()
- test_extract_features_all_fields_present()
- test_feature_count_matches_expected()

test_scoring.py:
- test_classify_risk_boundaries()  # 29.9→CRITIQUE, 30→ELEVE, etc.
- test_recommandation_matches_risk()
- test_score_range_0_to_100()
- test_predict_endpoint_valid_request()
- test_predict_endpoint_missing_required_field_422()

═══════════════════════════════════════════════════════════════
PART 11 — SCRIPTS
═══════════════════════════════════════════════════════════════

scripts/init.sh:
#!/bin/bash
set -e
echo "Attente de PostgreSQL..."
until pg_isready -h localhost -U $DB_USER; do sleep 2; done

echo "Attente de Keycloak..."
until curl -sf http://localhost:8080/health; do sleep 3; done

echo "Initialisation du bucket MinIO..."
mc alias set local http://localhost:9000 $MINIO_USER $MINIO_PASSWORD
mc mb --ignore-existing local/debt-collector-docs
mc mb --ignore-existing local/mlflow-artifacts

echo "Configuration du realm Keycloak..."
./scripts/seed-keycloak.sh

echo "Entraînement du modèle ML initial..."
./scripts/train-model.sh

echo "Initialisation terminée."

scripts/seed-keycloak.sh:
# Using Keycloak Admin REST API:
# 1. Get admin token
# 2. Create realm "debt-collector"
# 3. Create client "dc-frontend" (public, redirect URIs: http://localhost/*)
# 4. Create client "dc-backend" (confidential, service account)
# 5. Create realm roles: ADMIN, AGENT, SUPERVISEUR
# 6. Create users with passwords:
#    admin@dc.ma / Admin123! → role ADMIN
#    agent1@dc.ma / Agent123! → role AGENT
#    agent2@dc.ma / Agent123! → role AGENT
#    agent3@dc.ma / Agent123! → role AGENT
# Implement with curl calls to Keycloak Admin REST API

scripts/train-model.sh:
#!/bin/bash
cd backend/scoring-service
pip install -r requirements.txt -q
python -c "from app.ml.trainer import train_and_register; train_and_register()"
echo "Modèle entraîné et enregistré dans MLflow."

═══════════════════════════════════════════════════════════════
PART 12 — README.md
═══════════════════════════════════════════════════════════════

Generate a complete README.md with:

1. Project description (French)
2. ASCII architecture diagram showing all services
3. Full tech stack table (technologie | version | rôle)
4. Prerequisites list with versions
5. Quick start (5 commands: clone, cp .env.example .env, 
   docker-compose up -d, ./scripts/init.sh, open browser)
6. Service URLs table:
   App Angular         → http://localhost
   API BFF Swagger     → http://localhost:9090/swagger-ui.html
   Scoring API docs    → http://localhost:8000/docs
   Keycloak Admin      → http://localhost:8080
   MinIO Console       → http://localhost:9001
   MLflow UI           → http://localhost:5000
   Prometheus          → http://localhost:9090/actuator/prometheus
7. Test accounts table (email | password | role)
8. Development guide (run each service locally)
9. Environment variables reference

═══════════════════════════════════════════════════════════════
GENERATION RULES — MANDATORY
═══════════════════════════════════════════════════════════════

1.  Generate ALL files completely — zero placeholders, zero "// TODO"
2.  Every class: fully implemented with real business logic
3.  All DTOs: Bean Validation annotations (@NotNull, @Size, @Min, @Max)
4.  All controllers: @PreAuthorize for role checks + @Operation for Swagger
5.  All services: @Transactional where data is mutated
6.  Error messages: in French (user-facing) and English (logs)
7.  All API responses: wrapped in ApiResponse<T>
8.  Logs: SLF4J in French ("Création du dossier {}", "Score calculé: {}")
9.  Zero hardcoded secrets — all via environment variables
10. All Dockerfiles: multi-stage builds for minimal image size
11. Java 21: use Virtual Threads where beneficial (I/O operations)
    (@Bean ThreadPoolTaskExecutor with setVirtualThreads(true))
12. Python: type hints everywhere, Pydantic v2 models
13. Angular: strict mode, typed HTTP client, no any types
14. CORS: restricted to explicit origins only, never wildcard *
15. Database: all queries use parameterized statements (no string concat)
16. Pagination: all list endpoints return PageResponse<T>
17. Audit: all mutations auto-logged via AuditEntityListener
18. Cache: @Cacheable on analytics endpoints, @CacheEvict on mutations