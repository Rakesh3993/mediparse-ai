from typing import Any
from uuid import UUID

from fastapi import APIRouter, Depends, Header, HTTPException, status
from pydantic import BaseModel

from app.api.dependencies import verify_internal_token
from app.core.config import Settings, get_settings
from app.services.extraction_service import job_store

router = APIRouter(
    prefix="/internal/v1",
    tags=["Internal Extractions"],
    dependencies=[Depends(verify_internal_token)],
)


class SubmitExtractionRequest(BaseModel):
    jobId: UUID
    documentId: UUID
    idempotencyKey: str | None = None
    documentType: str | None = None
    fileType: str | None = None
    filePath: str
    originalFileName: str | None = None


class JobStatusResponse(BaseModel):
    jobId: str
    status: str
    errorCode: str | None = None
    errorMessage: str | None = None
    result: dict[str, Any] | None = None


@router.post("/extractions", response_model=JobStatusResponse)
async def submit_extraction(
    payload: SubmitExtractionRequest,
    idempotency_key: str | None = Header(default=None, alias="Idempotency-Key"),
    settings: Settings = Depends(get_settings),
) -> JobStatusResponse:
    """Queue an asynchronous medical document extraction job."""
    record = job_store.submit(
        job_id=str(payload.jobId),
        idempotency_key=idempotency_key or payload.idempotencyKey,
        file_path=payload.filePath,
        file_type=payload.fileType,
        original_file_name=payload.originalFileName,
        settings=settings,
    )
    return JobStatusResponse(**record)


@router.get("/extractions/{job_id}", response_model=JobStatusResponse)
async def get_extraction_status(job_id: str) -> JobStatusResponse:
    """Poll the status and result of a submitted extraction job."""
    record = job_store.get(job_id)
    if record is None:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail=f"Extraction job not found: {job_id}",
        )
    return JobStatusResponse(**record)
