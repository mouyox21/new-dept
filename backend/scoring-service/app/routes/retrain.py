from fastapi import APIRouter, Depends, BackgroundTasks, status
from ..auth import require_role
from ..ml.trainer import train_and_register
from ..ml.model import reset_model
from ..ml.explainer import reset_explainer

router = APIRouter()

def run_retrain():
    try:
        train_and_register()
        reset_model()
        reset_explainer()
    except Exception as e:
        import logging
        logging.getLogger(__name__).error(f"Retraining task failed: {str(e)}")

@router.post("/retrain", status_code=status.HTTP_202_ACCEPTED)
async def trigger_retrain(background_tasks: BackgroundTasks, current_user: dict = Depends(require_role(["ADMIN"]))):
    background_tasks.add_task(run_retrain)
    return {"status": "retraining started in background"}
