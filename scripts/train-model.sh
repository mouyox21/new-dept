#!/usr/bin/env bash
set -e

echo "Starting model training..."

# Check if scoring-service container is running
CONTAINER_ID=$(docker compose ps -q scoring-service 2>/dev/null || docker-compose ps -q scoring-service 2>/dev/null || echo "")

if [ ! -z "${CONTAINER_ID}" ]; then
  echo "Found running scoring-service container. Running trainer inside container..."
  docker exec -it "${CONTAINER_ID}" python -m app.ml.trainer
else
  echo "scoring-service container is not running. Attempting local training..."
  cd backend/scoring-service
  export DB_HOST="localhost"
  export DB_USER="debt_collector"
  export DB_PASSWORD="password"
  export MLFLOW_TRACKING_URI="http://localhost:5000"
  
  if [ -d "venv" ]; then
    source venv/bin/activate || source venv/Scripts/activate
  fi
  
  python -m app.ml.trainer
fi

echo "Model training completed."
