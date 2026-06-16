import os
import pickle
import logging

logger = logging.getLogger(__name__)
_explainer = None

def get_explainer():
    global _explainer
    if _explainer is not None:
        return _explainer
        
    explainer_path = "app/ml/artifacts/explainer.pkl"
    if os.path.exists(explainer_path):
        logger.info("Loading explainer from local artifact...")
        with open(explainer_path, "rb") as f:
            _explainer = pickle.load(f)
    else:
        logger.info("Local explainer not found. Loading model to auto-train...")
        from .model import get_model
        get_model()
        with open(explainer_path, "rb") as f:
            _explainer = pickle.load(f)
            
    return _explainer

def reset_explainer():
    global _explainer
    _explainer = None
