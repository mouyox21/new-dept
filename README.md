# Debt Collector Platform - Monorepo

Welcome to the **Debt Collector Platform**, a modern, high-performance, containerized debt collection and recovery management system. This monorepo hosts the complete suite of microservices, rules engine, predictive scoring modules, and rich web application.

---

## 🏛️ System Architecture & Stack

The platform consists of the following primary components:

```mermaid
graph TD
    Client[Browser / Angular App] -->|HTTPS / WSS| Nginx[Nginx Reverse Proxy]
    Nginx -->|Route /api| BFF[Spring Boot BFF-Core]
    Nginx -->|Route /api/scoring| FastAPI[FastAPI Scoring Service]
    BFF -->|Cache / WebSockets| Redis[Redis Cache]
    BFF -->|Save Scores / Process Context| Postgres[(PostgreSQL)]
    BFF -->|S3 Uploads| MinIO[MinIO Object Storage]
    BFF -->|Rules Execution| Drools[Drools Rules Engine]
    BFF -->|Orchestration| Flowable[Flowable BPMN Engine]
    FastAPI -->|Log Run Metrics| MLflow[MLflow Server]
    FastAPI -->|Query DB| Postgres
```

### Key Technologies:
- **Frontend**: Angular 18, RxJS, ECharts, STOMP Websockets.
- **BFF-Core**: Spring Boot 3.3.x, Flowable 7, Drools 9, Spring Security, Keycloak Auth, PostgreSQL, MinIO.
- **Batch Service**: Spring Batch, Redis, scheduler monitoring.
- **Scoring Service**: Python FastAPI, XGBoost, SHAP Explanations, MLflow.
- **Infrastructure**: Nginx, PostgreSQL 16, Redis 7, Keycloak 24, HashiCorp Vault.

---

## 🚀 Getting Started

### 1. Prerequisites
- Docker & Docker Compose
- Node.js 20+ (optional, for local frontend dev)
- JDK 21 & Maven (optional, for local backend dev)

### 2. Environment Setup
Copy the environment template and configure your secrets:
```bash
cp .env.example .env
```

### 3. Launch the Stack
Build and run all services in the background:
```bash
docker compose up --build -d
```

### 4. Initialize the Platform
Execute the setup script to provision Keycloak clients/roles/users, create MinIO buckets, and retrain the initial XGBoost model:
```bash
bash ./scripts/init.sh
```

---

## 🔑 Accounts & Credentials (Seed Data)

The following credentials are created by the seeding scripts for evaluation:

| Username | Password | Keycloak Role | Purpose |
|---|---|---|---|
| `admin1` | `password` | `ROLE_ADMIN` | Full admin control, retraining model |
| `super1` | `password` | `ROLE_SUPERVISEUR` | Supervisor dashboards, portfolio routing |
| `agent1` | `password` | `ROLE_AGENT` | Daily portfolio workspace, actions, recovery |

---

## 🔗 Port Mappings & API Documentation

| Service | Local URL | Description |
|---|---|---|
| **App Entrypoint** | [http://localhost](http://localhost) | Nginx proxy serving Angular app |
| **BFF-Core API** | [http://localhost/api/swagger-ui.html](http://localhost/api/swagger-ui.html) | REST BFF endpoints documentation |
| **Scoring API** | [http://localhost:8000/docs](http://localhost:8000/docs) | FastAPI Swagger UI |
| **Keycloak Admin** | [http://localhost:8080](http://localhost:8080) | Keycloak Identity provider dashboard |
| **MinIO Console** | [http://localhost:9001](http://localhost:9001) | S3-compatible object storage viewer |
| **MLflow Server** | [http://localhost:5000](http://localhost:5000) | Model runs and experiments metrics |

---

## 🧪 Testing

### Backend BFF Core Tests:
Run JUnit tests:
```bash
cd backend/bff-core
mvn test
```

### Python Scoring Service Tests:
Run pytest inside virtual environment or container:
```bash
cd backend/scoring-service
pytest
```
