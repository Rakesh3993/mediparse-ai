from datetime import date, datetime
import re
from typing import Any

from pydantic import BaseModel, Field, field_validator

VALID_DOCUMENT_CLASSES = {
    "PRESCRIPTION",
    "LAB_REPORT",
    "DISCHARGE_SUMMARY",
    "MEDICAL_CERTIFICATE",
    "OTHER",
}

VITAL_TYPE_ALIASES: dict[str, str] = {
    "BP": "BLOOD_PRESSURE",
    "BLOOD PRESSURE": "BLOOD_PRESSURE",
    "BLOOD_PRESSURE": "BLOOD_PRESSURE",
    "HR": "HEART_RATE",
    "PULSE": "HEART_RATE",
    "PULSE_RATE": "HEART_RATE",
    "HEART RATE": "HEART_RATE",
    "HEART_RATE": "HEART_RATE",
    "SPO2": "SPO2",
    "O2": "SPO2",
    "OXYGEN_SATURATION": "SPO2",
    "TEMP": "TEMPERATURE",
    "TEMPERATURE": "TEMPERATURE",
    "WT": "WEIGHT",
    "WEIGHT": "WEIGHT",
    "HT": "HEIGHT",
    "HEIGHT": "HEIGHT",
    "BMI": "BMI",
    "FBS": "FASTING_BLOOD_SUGAR",
    "FASTING_BLOOD_SUGAR": "FASTING_BLOOD_SUGAR",
    "RBS": "RANDOM_BLOOD_SUGAR",
    "RANDOM_BLOOD_SUGAR": "RANDOM_BLOOD_SUGAR",
    "PPBS": "POSTPRANDIAL_BLOOD_SUGAR",
    "POSTPRANDIAL_BLOOD_SUGAR": "POSTPRANDIAL_BLOOD_SUGAR",
    "RR": "RESPIRATORY_RATE",
    "RESPIRATORY_RATE": "RESPIRATORY_RATE",
}


def _normalize_iso_date(value: Any) -> str | None:
    if value is None:
        return None
    if isinstance(value, date):
        return value.isoformat()
    text = str(value).strip()
    if not text:
        return None
    if re.fullmatch(r"\d{4}-\d{2}-\d{2}", text):
        try:
            date.fromisoformat(text)
            return text
        except ValueError:
            return None
    for fmt in ("%d/%m/%Y", "%d-%m-%Y", "%m/%d/%Y", "%Y/%m/%d", "%d %b %Y", "%d %B %Y"):
        try:
            return datetime.strptime(text, fmt).date().isoformat()
        except ValueError:
            continue
    return None


def _clean_str_list(value: Any) -> list[str]:
    if not value:
        return []
    if isinstance(value, str):
        return [item.strip() for item in value.split(",") if item.strip()]
    if isinstance(value, list):
        return [str(item).strip() for item in value if item is not None and str(item).strip()]
    return []


class HospitalDto(BaseModel):
    name: str | None = None
    address: str | None = None
    city: str | None = None
    state: str | None = None
    country: str | None = None
    pinCode: str | None = None
    phoneNumber: str | None = None
    email: str | None = None
    website: str | None = None
    confidence: float | None = None
    evidence: str | None = None


class DoctorDto(BaseModel):
    name: str | None = None
    qualifications: str | None = None
    specialization: str | None = None
    registrationNumber: str | None = None
    signaturePresent: bool | None = None
    confidence: float | None = None
    evidence: str | None = None


class PatientDto(BaseModel):
    name: str | None = None
    age: int | None = None
    dateOfBirth: str | None = None
    gender: str | None = None
    patientIdentifier: str | None = None
    phoneNumber: str | None = None
    address: str | None = None
    confidence: float | None = None
    evidence: str | None = None

    @field_validator("dateOfBirth", mode="before")
    @classmethod
    def validate_dob(cls, v: Any) -> str | None:
        return _normalize_iso_date(v)

    @field_validator("age", mode="before")
    @classmethod
    def validate_age(cls, v: Any) -> int | None:
        if v is None or v == "":
            return None
        if isinstance(v, int):
            return v
        match = re.search(r"\d+", str(v))
        return int(match.group()) if match else None


class InvestigationDto(BaseModel):
    name: str | None = None
    investigationType: str | None = None
    instructions: str | None = None
    confidence: float | None = None
    evidence: str | None = None


class PrescriptionDto(BaseModel):
    prescriptionDate: str | None = None
    diagnosis: list[str] = Field(default_factory=list)
    chiefComplaints: list[str] = Field(default_factory=list)
    symptoms: list[str] = Field(default_factory=list)
    clinicalNotes: str | None = None
    advice: str | None = None
    followUpDate: str | None = None
    allergies: list[str] = Field(default_factory=list)
    investigations: list[InvestigationDto] = Field(default_factory=list)

    @field_validator("prescriptionDate", "followUpDate", mode="before")
    @classmethod
    def validate_dates(cls, v: Any) -> str | None:
        return _normalize_iso_date(v)

    @field_validator("diagnosis", "chiefComplaints", "symptoms", "allergies", mode="before")
    @classmethod
    def validate_str_lists(cls, v: Any) -> list[str]:
        return _clean_str_list(v)

    @field_validator("investigations", mode="before")
    @classmethod
    def validate_investigations(cls, v: Any) -> list[Any]:
        return v if isinstance(v, list) else []


class MedicineDto(BaseModel):
    originalName: str | None = None
    normalizedName: str | None = None
    brandName: str | None = None
    genericName: str | None = None
    strength: str | None = None
    dosage: str | None = None
    dosageForm: str | None = None
    route: str | None = None
    frequency: str | None = None
    duration: str | None = None
    quantity: str | None = None
    timing: str | None = None
    foodInstruction: str | None = None
    specialInstructions: str | None = None
    confidence: float | None = None
    evidence: str | None = None


class VitalDto(BaseModel):
    type: str | None = None
    value: float | None = None
    unit: str | None = None
    systolicValue: float | None = None
    diastolicValue: float | None = None
    measurementDate: str | None = None
    confidence: float | None = None
    evidence: str | None = None

    @field_validator("type", mode="before")
    @classmethod
    def normalize_vital_type(cls, v: Any) -> str | None:
        if v is None:
            return None
        key = str(v).strip().upper().replace("-", "_")
        return VITAL_TYPE_ALIASES.get(key, key)


class ExtractionResponseDto(BaseModel):
    documentClassification: str = "PRESCRIPTION"
    hospital: HospitalDto | None = None
    doctor: DoctorDto | None = None
    patient: PatientDto | None = None
    prescription: PrescriptionDto | None = None
    medicines: list[MedicineDto] = Field(default_factory=list)
    vitals: list[VitalDto] = Field(default_factory=list)
    overallConfidence: float | None = None
    metadata: dict[str, Any] = Field(default_factory=dict)

    @field_validator("documentClassification", mode="before")
    @classmethod
    def validate_classification(cls, v: Any) -> str:
        if not v:
            return "PRESCRIPTION"
        normalized = str(v).strip().upper().replace(" ", "_")
        return normalized if normalized in VALID_DOCUMENT_CLASSES else "OTHER"

    @field_validator("medicines", "vitals", mode="before")
    @classmethod
    def validate_lists(cls, v: Any) -> list[Any]:
        return v if isinstance(v, list) else []

    @field_validator("metadata", mode="before")
    @classmethod
    def validate_metadata(cls, v: Any) -> dict[str, Any]:
        return v if isinstance(v, dict) else {}
