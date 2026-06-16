# Implementation Plan - Debt Collector Platform

This document describes the plan for building and verifying the "Debt Collector" platform prototype. 

## Goal Description
Build the "Debt Collector" platform, a multi-service debt recovery management platform. The monorepo contains:
- `backend/bff-core`: Spring Boot 3.3 gateway with embedded Flowable BPMN & Drools Rule Engine.
- `backend/batch-service`: Spring Batch 5 processor for segmentation and scoring.
- `backend/scoring-service`: FastAPI service running XGBoost + SHAP explanations.
- `frontend/dc-app`: Angular 18 application with interactive dashboard, Kanban, and workflow tracking.
- Infrastructure: Postgres, Redis, Vault, Keycloak, MinIO, MLflow, Nginx proxy.

---

## User Review Required
> [!IMPORTANT]
> The monorepo expects specific local port bindings which must be free on your system:
> - Port `80` (Nginx Gateway)
> - Port `5432` (Postgres)
> - Port `6379` (Redis)
> - Port `8200` (HashiCorp Vault)
> - Port `8080` (Keycloak Auth)
> - Port `9000` / `9001` (MinIO API & Console)
> - Port `5000` (MLflow Server)
> - Port `9090` / `9091` (BFF & Batch Direct endpoints, accessible but proxies through Nginx)
> - Port `8000` (FastAPI scoring service, proxied through Nginx)

---

## Proposed Changes

### 📁 1. Monorepo Base & Docker Environment
Create the overall repository folder layout and define the infrastructure configuration.
- [NEW] [docker-compose.yml](file:///c:/Users/HP/Desktop/projet/new%20Dept/docker-compose.yml): Coordinates Postgres, Redis, Vault, Keycloak, MinIO, MLflow, and the application services.
- [NEW] [.env.example](file:///c:/Users/HP/Desktop/projet/new%20Dept/.env.example): Contains default credentials, DB secrets, and API tokens.
- [NEW] [.gitignore](file:///c:/Users/HP/Desktop/projet/new%20Dept/.gitignore): Configures files to ignore (credentials, targets, node_modules).
- [NEW] [nginx.conf](file:///c:/Users/HP/Desktop/projet/new%20Dept/nginx/nginx.conf): Routes the SPA, BFF `/api/`, FastAPI `/scoring/`, and WebSockets `/ws`.

---

### 🗄️ 2. Database Layer
Configure Flyway migrations in the BFF project structure.
- [NEW] [V1__schemas.sql](file:///c:/Users/HP/Desktop/projet/new%20Dept/backend/bff-core/src/main/resources/db/migration/V1__schemas.sql): Sets up custom schemas.
- [NEW] [V2__tables.sql](file:///c:/Users/HP/Desktop/projet/new%20Dept/backend/bff-core/src/main/resources/db/migration/V2__tables.sql): Creates all main tables (dossiers, credits, agents, workflows, auditing, comment rules).
- [NEW] [V3__seed.sql](file:///c:/Users/HP/Desktop/projet/new%20Dept/backend/bff-core/src/main/resources/db/migration/V3__seed.sql): Populates essential lookup reference data.

---

### 🐍 3. Scoring Service (Python FastAPI)
Deploy the XGBoost classification model.
- [NEW] [requirements.txt](file:///c:/Users/HP/Desktop/projet/new%20Dept/backend/scoring-service/requirements.txt): Installs dependencies including `shap`, `mlflow`, `fastapi`, and `xgboost`.
- [NEW] [main.py](file:///c:/Users/HP/Desktop/projet/new%20Dept/backend/scoring-service/app/main.py): Sets up the application, error handlers, and routers.
- [NEW] [features.py](file:///c:/Users/HP/Desktop/projet/new%20Dept/backend/scoring-service/app/ml/features.py): Encapsulates mathematical transformations and safe division.
- [NEW] [trainer.py](file:///c:/Users/HP/Desktop/projet/new%20Dept/backend/scoring-service/app/ml/trainer.py): Runs stratified K-Fold XGBoost training on generated data and registers model to MLflow.
- [NEW] [predict.py](file:///c:/Users/HP/Desktop/projet/new%20Dept/backend/scoring-service/app/routes/predict.py): Executes XGBoost inferences, retrieves SHAP impact values, and logs to database.

---

### ☕ 4. BFF Core Service (Spring Boot)
Set up the central BFF application with Flowable BPMN and Drools rules.
- [NEW] [pom.xml](file:///c:/Users/HP/Desktop/projet/new%20Dept/backend/bff-core/pom.xml): Core configurations.
- [NEW] [SecurityConfig.java](file:///c:/Users/HP/Desktop/projet/new%20Dept/backend/bff-core/src/main/java/com/debtcollector/bff/config/SecurityConfig.java): Keycloak JWT authentication mapping.
- [NEW] [recouvrement.bpmn20.xml](file:///c:/Users/HP/Desktop/projet/new%20Dept/backend/bff-core/src/main/resources/processes/recouvrement.bpmn20.xml): Defines the Flowable BPMN workflow.
- [NEW] [segmentation.drl](file:///c:/Users/HP/Desktop/projet/new%20Dept/backend/bff-core/src/main/resources/rules/segmentation.drl): Evaluates risk category rules.
- [NEW] Controllers, Services & Repositories: Under `com.debtcollector.bff.module` for Dossiers, Clients, Portfolios, Analytics, and Workflows.

---

### ⚙️ 5. Batch Service (Spring Batch)
Batch runner for long-running workflows.
- [NEW] [pom.xml](file:///c:/Users/HP/Desktop/projet/new%20Dept/backend/batch-service/pom.xml): Batch runner details.
- [NEW] Jobs and Schedulers: `SegmentationJob`, `ScoringBatchJob`, and `SlaMonitorJob` with controllers.

---

### 🎨 6. Angular 18 Frontend
Modern, aesthetic UI dashboard.
- [NEW] Modules, Services, & Guards: Configured standalone route definitions, guards, and STOMP websocket integrations.
- [NEW] Custom components: score gauge widget (animated SVG with SHAP features chart), SLA countdown timer, and interactive Kanban.

---

### 📜 7. Setup & Automation Scripts
- [NEW] [seed-keycloak.sh](file:///c:/Users/HP/Desktop/projet/new%20Dept/scripts/seed-keycloak.sh): Automatically initializes clients, roles, and test users.
- [NEW] [init.sh](file:///c:/Users/HP/Desktop/projet/new%20Dept/scripts/init.sh): Orchestrates infrastructure bootstrapping.

---

## Verification Plan

### Automated Tests
1. **Python Scoring Service Verification**:
   Run pytest unit tests inside `scoring-service`:
   `pytest app/tests/`
2. **Spring Boot Verification**:
   Run Maven tests inside `bff-core` and `batch-service`:
   `mvn clean test`

### Manual Verification
1. Run `docker-compose up -d --build` to launch infrastructure and applications.
2. Run `./scripts/init.sh` to configure Keycloak, MinIO buckets, and train the baseline model.
3. Access UI at `http://localhost` and log in with generated agent accounts.
4. Verify dynamic score calculation, Flowable workflow steps advancement, and real-time dashboard analytics.
