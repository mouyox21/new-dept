from pydantic_settings import BaseSettings
from pydantic import Field
from typing import Optional

class Settings(BaseSettings):
    db_host: str = Field("localhost", validation_alias="DB_HOST")
    db_user: str = Field("postgres", validation_alias="DB_USER")
    db_password: str = Field("postgres_password_123", validation_alias="DB_PASSWORD")
    db_port: str = Field("5432", validation_alias="DB_PORT")
    db_name: str = Field("debt_collector", validation_alias="DB_NAME")
    
    mlflow_tracking_uri: str = Field("http://localhost:5000", validation_alias="MLFLOW_TRACKING_URI")
    mlflow_s3_endpoint_url: str = Field("http://localhost:9000", validation_alias="MLFLOW_S3_ENDPOINT_URL")
    aws_access_key_id: str = Field("minio_admin_user", validation_alias="AWS_ACCESS_KEY_ID")
    aws_secret_access_key: str = Field("minio_admin_password_123", validation_alias="AWS_SECRET_ACCESS_KEY")
    
    keycloak_url: str = Field("http://localhost:8080", validation_alias="KEYCLOAK_URL")
    keycloak_realm: str = Field("debt-collector", validation_alias="KEYCLOAK_REALM")
    
    model_name: str = "debt-collector-scoring"
    model_alias: str = "champion" # or latest
    
    class Config:
        env_file = ".env"
        extra = "ignore"

settings = Settings()
