#!/usr/bin/env bash
set -e

echo "========================================="
echo "  Debt Collector Platform Init Script"
echo "========================================="

# 1. Wait for Postgres
echo "Checking Postgres database readiness..."
until pg_isready -h localhost -p 5432 -U debt_collector >/dev/null 2>&1; do
  echo "Waiting for Postgres to be ready..."
  sleep 2
done
echo "Postgres is ready!"

# 2. Wait for Keycloak
echo "Checking Keycloak auth readiness..."
until curl -s http://localhost:8080/realms/master >/dev/null; do
  echo "Waiting for Keycloak on port 8080..."
  sleep 3
done
echo "Keycloak is ready!"

# 3. Setup MinIO Buckets
echo "Configuring MinIO storage..."
if command -v mc &> /dev/null; then
  mc alias set myminio http://localhost:9000 minioadmin minioadmin
  mc mb --ignore-existing myminio/dossiers
  mc mb --ignore-existing myminio/mlflow-artifacts
  mc anonymous set public myminio/dossiers
  echo "MinIO buckets configured successfully."
else
  echo "mc command-line tool not found, skipping MinIO bucket creation."
  echo "Make sure to manually create buckets 'dossiers' and 'mlflow-artifacts' in MinIO Console (http://localhost:9001)."
fi

# 4. Provision Keycloak Users
echo "Seeding Keycloak auth realm and clients..."
if [ -f "./scripts/seed-keycloak.sh" ]; then
  bash ./scripts/seed-keycloak.sh
else
  echo "seed-keycloak.sh script not found, skipping."
fi

# 5. Train Initial ML Model
echo "Training initial risk assessment scoring model..."
if [ -f "./scripts/train-model.sh" ]; then
  bash ./scripts/train-model.sh
else
  echo "train-model.sh script not found, skipping."
fi

echo "========================================="
echo "  Initialization Completed Successfully!"
echo "========================================="
