from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware
from prometheus_fastapi_instrumentator import Instrumentator
from .routes import health, predict, explain, history, distribution, retrain
import logging

logging.basicConfig(level=logging.INFO)
logger = logging.getLogger(__name__)

app = FastAPI(
    title="Debt Collector Scoring Service",
    description="FastAPI service serving XGBoost models and SHAP explanations for debt recovery prediction.",
    version="1.0.0"
)

# Explicit CORS
origins = [
    "http://localhost",
    "http://localhost:4200",
    "http://localhost:80"
]

app.add_middleware(
    CORSMiddleware,
    allow_origins=origins,
    allow_credentials=True,
    allow_methods=["GET", "POST", "PUT", "DELETE", "OPTIONS"],
    allow_headers=["Authorization", "Content-Type", "X-Requested-With"],
)

# Prometheus instrumentation
Instrumentator().instrument(app).expose(app)

# Include routers
app.include_router(health.router)
app.include_router(predict.router, prefix="/api/scoring", tags=["Scoring"])
app.include_router(explain.router, prefix="/api/scoring", tags=["Explanations"])
app.include_router(history.router, prefix="/api/scoring", tags=["History"])
app.include_router(distribution.router, prefix="/api/scoring", tags=["Analytics"])
app.include_router(retrain.router, prefix="/api/scoring", tags=["Retrain"])
