import asyncio
import base64
import json
from pathlib import Path
from typing import Any

import httpx

from app.core.config import Settings
from app.core.logging import get_logger
from app.schemas.extraction import ExtractionResponseDto

logger = get_logger(__name__)

EXTRACTION_PROMPT = """You are a medical prescription and document extraction engine.
Carefully read ALL visible text, stamps, letterheads, tables, and handwritten notes in the provided medical document.
Return ONLY a valid JSON object matching this exact schema (use null for unknown scalar fields and [] for empty arrays; dates must be YYYY-MM-DD or null):
{
  "documentClassification": "PRESCRIPTION" | "LAB_REPORT" | "DISCHARGE_SUMMARY" | "MEDICAL_CERTIFICATE" | "OTHER",
  "hospital": {
    "name": string | null,
    "address": string | null,
    "city": string | null,
    "state": string | null,
    "country": string | null,
    "pinCode": string | null,
    "phoneNumber": string | null,
    "email": string | null,
    "website": string | null,
    "confidence": number | null,
    "evidence": string | null
  },
  "doctor": {
    "name": string | null,
    "qualifications": string | null,
    "specialization": string | null,
    "registrationNumber": string | null,
    "signaturePresent": boolean | null,
    "confidence": number | null,
    "evidence": string | null
  },
  "patient": {
    "name": string | null,
    "age": integer | null,
    "dateOfBirth": "YYYY-MM-DD" | null,
    "gender": string | null,
    "patientIdentifier": string | null,
    "phoneNumber": string | null,
    "address": string | null,
    "confidence": number | null,
    "evidence": string | null
  },
  "prescription": {
    "prescriptionDate": "YYYY-MM-DD" | null,
    "diagnosis": [string],
    "chiefComplaints": [string],
    "symptoms": [string],
    "clinicalNotes": string | null,
    "advice": string | null,
    "followUpDate": "YYYY-MM-DD" | null,
    "allergies": [string],
    "investigations": [
      {
        "name": string | null,
        "investigationType": string | null,
        "instructions": string | null,
        "confidence": number | null,
        "evidence": string | null
      }
    ]
  },
  "medicines": [
    {
      "originalName": string | null,
      "normalizedName": string | null,
      "brandName": string | null,
      "genericName": string | null,
      "strength": string | null,
      "dosage": string | null,
      "dosageForm": string | null,
      "route": string | null,
      "frequency": string | null,
      "duration": string | null,
      "quantity": string | null,
      "timing": string | null,
      "foodInstruction": string | null,
      "specialInstructions": string | null,
      "confidence": number | null,
      "evidence": string | null
    }
  ],
  "vitals": [
    {
      "type": "BLOOD_PRESSURE" | "HEART_RATE" | "SPO2" | "TEMPERATURE" | "WEIGHT" | "HEIGHT" | "BMI" | "FASTING_BLOOD_SUGAR" | "RANDOM_BLOOD_SUGAR" | "POSTPRANDIAL_BLOOD_SUGAR" | "RESPIRATORY_RATE",
      "value": number | null,
      "unit": string | null,
      "systolicValue": number | null,
      "diastolicValue": number | null,
      "measurementDate": null,
      "confidence": number | null,
      "evidence": string | null
    }
  ],
  "overallConfidence": number,
  "metadata": {}
}"""


def _infer_mime_type(file_type: str | None, file_name: str | None) -> str:
    candidate = (file_type or "").strip().lower()
    if candidate in {"image/jpeg", "image/jpg", "image/png", "application/pdf"}:
        return "image/jpeg" if candidate == "image/jpg" else candidate
    lower_name = (file_name or "").strip().lower()
    if lower_name.endswith(".pdf") or candidate == "pdf":
        return "application/pdf"
    if lower_name.endswith(".png") or candidate == "png":
        return "image/png"
    return "image/jpeg"


def _strip_json_fences(raw_text: str) -> str:
    text = raw_text.strip()
    if text.startswith("```"):
        lines = text.splitlines()
        if lines and lines[0].startswith("```"):
            lines = lines[1:]
        if lines and lines[-1].strip() == "```":
            lines = lines[:-1]
        text = "\n".join(lines).strip()
    return text


async def _discover_gemini_models(
    client: httpx.AsyncClient, api_key: str
) -> list[str]:
    """Query ListModels to find available Gemini models supporting generateContent."""
    resp = await client.get(
        "https://generativelanguage.googleapis.com/v1beta/models",
        headers={"x-goog-api-key": api_key},
    )
    if resp.is_error:
        logger.warning(
            "ListModels failed",
            extra={"statusCode": resp.status_code, "body": resp.text[:300]},
        )
        return []

    models = resp.json().get("models") or []
    preferred: list[str] = []
    fallback: list[str] = []
    excluded = ("embedding", "imagen", "veo", "aqa", "tts", "audio", "live", "robotics")
    for m in models:
        methods = m.get("supportedGenerationMethods") or []
        if "generateContent" not in methods:
            continue
        raw_name = m.get("name") or ""
        model_id = raw_name.removeprefix("models/")
        lower = model_id.lower()
        if "gemini" not in lower or any(tok in lower for tok in excluded):
            continue
        if "flash" in lower:
            preferred.append(model_id)
        else:
            fallback.append(model_id)

    return preferred + fallback


async def _call_gemini(
    file_bytes: bytes, mime_type: str, settings: Settings
) -> dict[str, Any]:
    api_key = settings.gemini_api_key.strip()
    if not api_key or api_key == "your_gemini_api_key_here":
        raise ValueError("GEMINI_API_KEY is not configured in mediparse-ai-service")

    encoded = base64.b64encode(file_bytes).decode("ascii")
    payload = {
        "contents": [
            {
                "role": "user",
                "parts": [
                    {"text": EXTRACTION_PROMPT},
                    {"inline_data": {"mime_type": mime_type, "data": encoded}},
                ],
            }
        ],
        "generationConfig": {
            "temperature": settings.llm_temperature,
            "responseMimeType": "application/json",
        },
    }
    headers = {
        "Content-Type": "application/json",
        "x-goog-api-key": api_key,
    }

    candidate_models = list(
        dict.fromkeys(
            [settings.gemini_model, "gemini-2.5-flash", "gemini-2.0-flash"]
        )
    )

    def _build_urls(models: list[str]) -> list[str]:
        urls: list[str] = []
        if api_key.startswith("AQ."):
            for model in models:
                urls.append(
                    f"https://aiplatform.googleapis.com/v1/publishers/google/models/{model}:generateContent"
                )
        for model in models:
            urls.append(
                f"https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent"
            )
        return urls

    last_error = "No Gemini endpoints attempted"
    body: dict[str, Any] | None = None
    async with httpx.AsyncClient(timeout=settings.llm_timeout_seconds) as client:
        tried_urls: set[str] = set()
        for url in _build_urls(candidate_models):
            tried_urls.add(url)
            response = await client.post(url, headers=headers, json=payload)
            if not response.is_error:
                body = response.json()
                break
            last_error = f"Gemini API error {response.status_code} ({url}): {response.text}"
            if response.status_code not in {403, 404}:
                raise RuntimeError(last_error)

        if body is None:
            discovered = await _discover_gemini_models(client, api_key)
            for model in discovered:
                url = f"https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent"
                if url in tried_urls:
                    continue
                response = await client.post(url, headers=headers, json=payload)
                if not response.is_error:
                    body = response.json()
                    break
                last_error = f"Gemini API error {response.status_code} ({url}): {response.text}"
                if response.status_code not in {403, 404}:
                    raise RuntimeError(last_error)

    if body is None:
        raise RuntimeError(last_error)

    candidates = body.get("candidates") or []
    if not candidates:
        raise ValueError("Gemini returned no candidates")
    parts = candidates[0].get("content", {}).get("parts") or []
    text = "".join(part.get("text", "") for part in parts)
    return json.loads(_strip_json_fences(text))


async def _call_openai_compatible(
    file_bytes: bytes,
    mime_type: str,
    base_url: str,
    api_key: str,
    model: str,
    timeout_seconds: int,
    temperature: float,
) -> dict[str, Any]:
    if mime_type == "application/pdf":
        raise ValueError(
            "PDF extraction requires LLM_PROVIDER=gemini; OpenAI/local vision endpoints expect images."
        )

    encoded = base64.b64encode(file_bytes).decode("ascii")
    data_url = f"data:{mime_type};base64,{encoded}"
    headers: dict[str, str] = {"Content-Type": "application/json"}
    if api_key:
        headers["Authorization"] = f"Bearer {api_key}"

    payload = {
        "model": model,
        "temperature": temperature,
        "response_format": {"type": "json_object"},
        "messages": [
            {
                "role": "user",
                "content": [
                    {"type": "text", "text": EXTRACTION_PROMPT},
                    {"type": "image_url", "image_url": {"url": data_url}},
                ],
            }
        ],
    }

    endpoint = f"{base_url.rstrip('/')}/chat/completions"
    async with httpx.AsyncClient(timeout=timeout_seconds) as client:
        response = await client.post(endpoint, headers=headers, json=payload)
        if response.is_error:
            raise RuntimeError(
                f"LLM API error {response.status_code}: {response.text}"
            )
        body = response.json()

    content = body["choices"][0]["message"]["content"]
    return json.loads(_strip_json_fences(content))


async def extract_document_data(
    file_path: str,
    file_type: str | None,
    original_file_name: str | None,
    settings: Settings,
) -> dict[str, Any]:
    path = Path(file_path)
    if not path.is_file():
        raise FileNotFoundError(f"Document file not found at path: {file_path}")

    file_bytes = path.read_bytes()
    mime_type = _infer_mime_type(file_type, original_file_name)
    provider = settings.llm_provider.strip().lower()

    if provider == "gemini":
        raw_result = await _call_gemini(file_bytes, mime_type, settings)
    elif provider == "openai":
        api_key = settings.openai_api_key.strip()
        if not api_key or api_key == "your_openai_api_key_here":
            raise ValueError("OPENAI_API_KEY is not configured in mediparse-ai-service")
        raw_result = await _call_openai_compatible(
            file_bytes=file_bytes,
            mime_type=mime_type,
            base_url="https://api.openai.com/v1",
            api_key=api_key,
            model=settings.openai_model,
            timeout_seconds=settings.llm_timeout_seconds,
            temperature=settings.llm_temperature,
        )
    elif provider == "local":
        raw_result = await _call_openai_compatible(
            file_bytes=file_bytes,
            mime_type=mime_type,
            base_url=settings.local_llm_base_url,
            api_key="",
            model=settings.local_llm_model,
            timeout_seconds=settings.llm_timeout_seconds,
            temperature=settings.llm_temperature,
        )
    else:
        raise ValueError(f"Unsupported LLM_PROVIDER: {settings.llm_provider}")

    validated = ExtractionResponseDto.model_validate(raw_result)
    return validated.model_dump()


class ExtractionJobStore:
    """In-memory job tracker for asynchronous document extractions."""

    def __init__(self) -> None:
        self._jobs: dict[str, dict[str, Any]] = {}
        self._idempotency_index: dict[str, str] = {}
        self._tasks: set[asyncio.Task[None]] = set()

    def get(self, job_id: str) -> dict[str, Any] | None:
        return self._jobs.get(job_id)

    def submit(
        self,
        *,
        job_id: str,
        idempotency_key: str | None,
        file_path: str,
        file_type: str | None,
        original_file_name: str | None,
        settings: Settings,
    ) -> dict[str, Any]:
        if idempotency_key and idempotency_key in self._idempotency_index:
            existing_id = self._idempotency_index[idempotency_key]
            if existing_id in self._jobs:
                return self._jobs[existing_id]

        record: dict[str, Any] = {
            "jobId": job_id,
            "status": "PROCESSING",
            "errorCode": None,
            "errorMessage": None,
            "result": None,
        }
        self._jobs[job_id] = record
        if idempotency_key:
            self._idempotency_index[idempotency_key] = job_id

        task = asyncio.create_task(
            self._run_job(
                job_id=job_id,
                file_path=file_path,
                file_type=file_type,
                original_file_name=original_file_name,
                settings=settings,
            )
        )
        self._tasks.add(task)
        task.add_done_callback(self._tasks.discard)
        return record

    async def _run_job(
        self,
        *,
        job_id: str,
        file_path: str,
        file_type: str | None,
        original_file_name: str | None,
        settings: Settings,
    ) -> None:
        try:
            result = await extract_document_data(
                file_path=file_path,
                file_type=file_type,
                original_file_name=original_file_name,
                settings=settings,
            )
            self._jobs[job_id] = {
                "jobId": job_id,
                "status": "COMPLETED",
                "errorCode": None,
                "errorMessage": None,
                "result": result,
            }
            logger.info("Completed extraction job", extra={"jobId": job_id})
        except Exception as exc:
            logger.error(
                "Extraction job failed",
                extra={"jobId": job_id, "error": str(exc)},
            )
            self._jobs[job_id] = {
                "jobId": job_id,
                "status": "FAILED",
                "errorCode": type(exc).__name__.upper(),
                "errorMessage": str(exc),
                "result": None,
            }


job_store = ExtractionJobStore()
