import os
import pickle
import logging

logger = logging.getLogger(__name__)
_model = None

def get_model():
    global _model
    if _model is not None:
        return _model
        
    model_path = "app/ml/artifacts/model.pkl"
    if os.path.exists(model_path):
        logger.info("Loading model from local artifact...")
        with open(model_path, "rb") as f:
            _model = pickle.load(f)
    else:
        logger.info("Local model not found. Running auto-training...")
        from .trainer import train_and_register
        train_and_register()
        with open(model_path, "rb") as f:
            _model = pickle.load(f)
            
    return _model

def reset_model():
    global _model
    _model = None
