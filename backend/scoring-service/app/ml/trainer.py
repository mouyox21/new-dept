import pandas as pd
import numpy as np
import os
import xgboost as xgb
import shap
import mlflow
import mlflow.xgboost
from sklearn.model_selection import train_test_split, StratifiedKFold
from sklearn.metrics import accuracy_score, roc_auc_score, precision_score, recall_score, f1_score
from .synthetic_data import generate_synthetic_data
from .features import extract_features, FEATURES
from ..config import settings
import pickle
import logging

logging.basicConfig(level=logging.INFO)
logger = logging.getLogger(__name__)

def train_and_register():
    # 1. Generate data
    logger.info("Generating synthetic training data...")
    df = generate_synthetic_data(2000)
    
    # 2. Feature engineering
    X_rows = []
    for _, row in df.iterrows():
        from ..schemas.request import ScoringRequest
        req = ScoringRequest(
            dossier_id=int(row['dossier_id']),
            solde=float(row['solde']),
            montant_provision=float(row['montant_provision']),
            montant_initial=float(row['montant_initial']),
            taux_interet=float(row['taux_interet']),
            nombre_echeances=int(row['nombre_echeances']),
            echeances_impayees=int(row['echeances_impayees']),
            delai_premier_impaye_jours=int(row['delai_premier_impaye_jours']),
            nombre_contacts_precedents=int(row['nombre_contacts_precedents']),
            nombre_promesses_non_tenues=int(row['nombre_promesses_non_tenues']),
            valeur_garanties=float(row['valeur_garanties']),
            type_garantie_principale=str(row['type_garantie_principale']),
            type_personne=str(row['type_personne']),
            anciennete_client_jours=int(row['anciennete_client_jours']),
            nombre_reclamations=int(row['nombre_reclamations'])
        )
        feats = extract_features(req)
        X_rows.append(feats[0])
    
    X = np.array(X_rows, dtype=np.float32)
    y = df['recouvrement_success'].values
    
    # 3. Train/test split 80/20, stratified
    X_train, X_test, y_train, y_test = train_test_split(
        X, y, test_size=0.2, random_state=42, stratify=y
    )
    
    # 5. Model params
    params = {
        'n_estimators': 200,
        'max_depth': 6,
        'learning_rate': 0.05,
        'subsample': 0.8,
        'colsample_bytree': 0.8,
        'eval_metric': 'auc',
        'random_state': 42
    }
    
    # 5. 5-fold cross-validation
    cv = StratifiedKFold(n_splits=5, shuffle=True, random_state=42)
    cv_model = xgb.XGBClassifier(**params)
    
    cv_aucs = []
    for train_idx, val_idx in cv.split(X_train, y_train):
        X_tr, X_val = X_train[train_idx], X_train[val_idx]
        y_tr, y_val = y_train[train_idx], y_train[val_idx]
        cv_model.fit(X_tr, y_tr, eval_set=[(X_val, y_val)], verbose=False)
        preds_val = cv_model.predict_proba(X_val)[:, 1]
        cv_aucs.append(roc_auc_score(y_val, preds_val))
    
    mean_cv_auc = np.mean(cv_aucs)
    logger.info(f"Mean CV AUC: {mean_cv_auc:.4f}")
    
    # 6. Train on full train set
    model = xgb.XGBClassifier(**params)
    
    # Configure MLflow environment
    os.environ["MLFLOW_S3_ENDPOINT_URL"] = settings.mlflow_s3_endpoint_url
    os.environ["AWS_ACCESS_KEY_ID"] = settings.aws_access_key_id
    os.environ["AWS_SECRET_ACCESS_KEY"] = settings.aws_secret_access_key
    
    mlflow.set_tracking_uri(settings.mlflow_tracking_uri)
    try:
        mlflow.set_experiment("Debt_Collector_Scoring")
        with mlflow.start_run():
            mlflow.log_params(params)
            mlflow.log_metric("mean_cv_auc", mean_cv_auc)
            
            model.fit(X_train, y_train)
            
            test_probs = model.predict_proba(X_test)[:, 1]
            test_preds = model.predict(X_test)
            
            metrics = {
                "accuracy": accuracy_score(y_test, test_preds),
                "auc": roc_auc_score(y_test, test_probs),
                "precision": precision_score(y_test, test_preds),
                "recall": recall_score(y_test, test_preds),
                "f1": f1_score(y_test, test_preds)
            }
            logger.info(f"Evaluation metrics: {metrics}")
            for m_name, m_val in metrics.items():
                mlflow.log_metric(m_name, m_val)
            
            mlflow.xgboost.log_model(
                model, 
                artifact_path="model",
                registered_model_name=settings.model_name
            )
            logger.info("Model registered in MLflow model registry.")
    except Exception as e:
        logger.warning(f"MLflow connection issue: {str(e)}. Training local fallback model only.")
        model.fit(X_train, y_train)
    
    # Save the model and explainer locally
    os.makedirs("app/ml/artifacts", exist_ok=True)
    with open("app/ml/artifacts/model.pkl", "wb") as f:
        pickle.dump(model, f)
        
    logger.info("Generating SHAP TreeExplainer...")
    explainer = shap.TreeExplainer(model)
    with open("app/ml/artifacts/explainer.pkl", "wb") as f:
        pickle.dump(explainer, f)
    
    logger.info("Model and explainer successfully saved to app/ml/artifacts/")

if __name__ == "__main__":
    train_and_register()
