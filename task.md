# Project: Debt Collector - Development Tasks

This task list tracks the development progress of the "Debt Collector" platform.

## 📁 1. Monorepo & Infrastructure Setup
- [x] Initialize monorepo directory structure:
  - [x] `nginx/`
  - [x] `scripts/`
  - [x] `backend/bff-core/`
  - [x] `backend/batch-service/`
  - [x] `backend/scoring-service/`
  - [x] `frontend/dc-app/`
- [x] Create base configurations:
  - [x] `.env.example` file with placeholder environment variables
  - [x] `.gitignore` configured for Java, Python, Angular, Docker, and environment files
  - [x] `docker-compose.yml` for database, cache, auth, storage, and custom services
  - [x] `nginx/nginx.conf` for reverse proxy, security headers, caching, and websockets

## 🗄️ 2. Database Schema & Migrations
- [x] Create Flyway migrations:
  - [x] `V1__schemas.sql`: Create schemas (`client_mgmt`, `dossier_mgmt`, `ops_mgmt`, `scoring_mgmt`, `workflow_mgmt`, `reclamation_mgmt`, `referentiel_mgmt`, `audit_mgmt`)
  - [x] `V2__tables.sql`: Create all table definitions, constraints, indexes, and foreign keys
  - [x] `V3__seed.sql`: Populate initial data (entities, agencies, currencies, client types, segments, SLA configs)

## ☕ 3. Backend: BFF-Core (Spring Boot)
- [x] Bootstrap project and set up `pom.xml` dependencies (Java 21, Spring Boot 3.3.x, Flowable 7.0.1, Drools 9.44.0, etc.)
- [x] Configure `application.yml` (Flyway, JPA, Redis cache, security, websocket, mail, MinIO, Flowable)
- [x] Implement Security and Configuration:
  - [x] `SecurityConfig.java`: Keycloak JWT integration, role checks, and CORS configuration
  - [x] `MinioConfig.java`: MinIO S3 client configuration
  - [x] `DroolsConfig.java`: KIE session configuration for segmentation rules
  - [x] `WebSocketConfig.java`: STOMP configuration
- [x] Implement Shared & Core infrastructure:
  - [x] `AuditableEntity.java` and `AuditEntityListener.java` for automated mutations logging
  - [x] Global exception handlers and custom exceptions
- [x] Implement Business Modules (Entities, Repositories, DTOs, Services, and Controllers):
  - [x] **Referentiel**: Entities, endpoints for Agency, Currency, Entity, ClientType
  - [x] **Client**: Personne, PersonnePhysique, PersonneMorale (Joined Inheritance)
  - [x] **Dossier**: Dossier, Credit, Garantie, PieceJointe (with MinIO storage), Segment
  - [x] **Portfolio**: Agent, Portfolio, Event (Visits, calls, hearings)
  - [x] **Workflow**: BPMN integration, custom Flowable delegates (`ScoringDelegate`, `AssignAgentDelegate`, etc.)
  - [x] **Scoring**: HistoriqueScore entity, ScoringServiceClient (FastAPI client with retry/timeout)
  - [x] **Reclamation**: Reclamation, Commentaire, HistoriqueReclamation, Notification (WebSocket push)
  - [x] **Analytics**: Native SQL KPI aggregations, Monthly evolution, performance reports (with caching)
- [x] Model Flowable BPMN Process:
  - [x] Write `recouvrement.bpmn20.xml` matching defined routing and timer boundaries
- [x] Implement Drools Rules:
  - [x] Write `segmentation.drl` with the 8 mandatory rules (segments, priorities, upgrades, critique flag)

## 🐍 4. Backend: Scoring Service (Python FastAPI)
- [x] Create `requirements.txt` with FastAPI, XGBoost, SHAP, MLflow, SQLAlchemy, python-jose, etc.
- [x] Setup FastAPI Application:
  - [x] `main.py` entrypoint and router registration
  - [x] `config.py` using `pydantic-settings`
  - [x] `database.py` for database session management
  - [x] `auth.py` for JWT validation using Keycloak public keys
- [x] Implement ML & Feature Engineering:
  - [x] `features.py`: Feature engineering (ratios, log transforms, safe division, labels)
  - [x] `synthetic_data.py`: Generator for 2000 realistic training rows
  - [x] `trainer.py`: XGBoost training, stratified split, K-fold CV, logging to MLflow
  - [x] `explainer.py` / `model.py`: Model loading, SHAP explainer singleton pattern
- [x] Implement API Routes:
  - [x] `predict.py`: Prediction route, SHAP factor analysis, and database logging
  - [x] `explain.py`: Explanations route
  - [x] `history.py`: Scoring history for a dossier
  - [x] `distribution.py`: Score distribution aggregator
  - [x] `retrain.py`: Model retraining trigger (admin only)
  - [x] `health.py`: Live check endpoint

## ⚙️ 5. Backend: Batch Service (Spring Boot Batch)
- [x] Setup Spring Batch project and shared configurations
- [x] Implement **SegmentationJob**:
  - [x] JPA reader for new/in-progress dossiers
  - [x] Drools item processor for segment rules firing
  - [x] Writer, Redis notification publisher
- [x] Implement **ScoringBatchJob**:
  - [x] Reader for outdated scores (unrated or > 7 days old)
  - [x] Scoring Batch processor (calls FastAPI predict)
  - [x] Writer for updates and score history logging
- [x] Implement **SlaMonitorJob**:
  - [x] Scheduled task (every 15 min) checking deadline breaches
  - [x] Flag setter, WebSocket notification emitter, Redis publisher
- [x] Implement `BatchJobController` endpoints to trigger/monitor jobs

## 🎨 6. Frontend: dc-app (Angular 18)
- [x] Initialize Angular 18 application with Nebular, Angular Material, ECharts, FullCalendar, Keycloak, etc.
- [x] Set up Core Services & Guards:
  - [x] Keycloak Authentication guards and interceptors (auto bearer token injection)
  - [x] API services for all backend resources
  - [x] WebSocket STOMP service and Notification service
- [x] Create Shared Layouts & Components:
  - [x] Main layout, sidebar, header (with search & notification panel)
  - [x] `score-gauge`: SVG circular animated gauge with top SHAP factors
  - [x] `workflow-stepper`: SLA visual timeline
  - [x] `sla-timer`: Countdown color timer (HH:MM:SS)
  - [x] `reclamation-kanban`: CDK drag and drop panel
  - [x] `bpmn-viewer`: Read-only BPMN process visualization
- [x] Implement Main Feature Views:
  - [x] Dashboard Home: KPI cards, ECharts graphs, mini-calendar
  - [x] Dossier List & Detail: general info, credits, guarantees, workflow actions, document upload, history
  - [x] Client Management: list and creation (physical / moral switch)
  - [x] Workflow board, Portfolio list with workload metrics
  - [x] Analytics dashboard: charts and agent performance
  - [x] Admin panel: segmentation rules, referential tables

## 🐳 7. Dockerization & Deployment
- [x] Create multi-stage `Dockerfile` for `bff-core`
- [x] Create `Dockerfile` for `scoring-service`
- [x] Create multi-stage `Dockerfile` for `dc-app` (frontend)
- [x] Write helper docker configuration for local Nginx setup

## 🧪 8. Testing & Validation
- [x] Backend Unit/Integration Tests:
  - [x] `DossierServiceTest` (creation, filtering, closure, soft delete validation)
  - [x] `WorkflowServiceTest` (flowable mocking, SLA breach validation)
  - [x] `ScoringClientTest` (FastAPI client exceptions/retries)
  - [x] `DroolsSegmentationTest` (rules check)
- [x] Python Scoring Tests:
  - [x] `test_features.py` (feature extraction verification)
  - [x] `test_scoring.py` (risk boundary, recommendation mapping, prediction endpoint testing)

## 📜 9. Initialization Scripts & Documentation
- [x] Create helper shell scripts:
  - [x] `scripts/init.sh`: checks DB/Keycloak readiness, configures MinIO, triggers seed script and model training
  - [x] `scripts/seed-keycloak.sh`: Keycloak admin calls to configure realm, clients, roles, and seed test accounts
  - [x] `scripts/train-model.sh`: standalone runner to train the initial ML model
- [x] Write the comprehensive `README.md` (architecture, URLs, stack, run commands, credentials)
