export interface ApiResponse<T> {
  success: boolean;
  message: string;
  data: T | null;
  errorCode?: string | null;
  errors?: Record<string, string> | null;
  timestamp: string;
}

export interface PagedResponse<T> {
  items: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
}

export interface NormalizedApiError {
  status: number;
  code: string;
  message: string;
  fieldErrors?: Record<string, string>;
  isNetworkError: boolean;
}

// --- Enums (matching Spring Boot entities) ---

export type DocumentType =
  | 'PRESCRIPTION'
  | 'LAB_REPORT'
  | 'DISCHARGE_SUMMARY'
  | 'MEDICAL_CERTIFICATE'
  | 'OTHER';

export type ProcessingStatus =
  | 'UPLOADED'
  | 'QUEUED'
  | 'PROCESSING'
  | 'EXTRACTED'
  | 'PARTIALLY_COMPLETED'
  | 'CONFIRMED'
  | 'FAILED';

export type ExtractionJobStatus =
  | 'QUEUED'
  | 'PROCESSING'
  | 'COMPLETED'
  | 'PARTIALLY_COMPLETED'
  | 'FAILED';

export type VitalType =
  | 'BLOOD_PRESSURE'
  | 'HEART_RATE'
  | 'SPO2'
  | 'TEMPERATURE'
  | 'WEIGHT'
  | 'HEIGHT'
  | 'BMI'
  | 'FASTING_BLOOD_SUGAR'
  | 'RANDOM_BLOOD_SUGAR'
  | 'POSTPRANDIAL_BLOOD_SUGAR'
  | 'RESPIRATORY_RATE';

export type PatientMatchStatus =
  | 'MATCHED'
  | 'MISSING_EXTRACTED_NAME'
  | 'MISMATCH'
  | 'MULTIPLE_CANDIDATES'
  | 'UNCERTAIN'
  | 'NO_EXISTING_PATIENTS';

export type ConfirmationStatus = 'CONFIRMED' | 'PARTIALLY_CONFIRMED';

// --- Auth & User DTOs ---

export interface UserResponse {
  id: string;
  fullName: string;
  email: string;
  phoneNumber: string | null;
  enabled: boolean;
  createdAt: string;
}

export interface AuthResponse {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  expiresInSeconds: number;
  user: UserResponse;
}

export interface LoginRequest {
  email: string;
  password: string;
}

export interface RegisterRequest {
  fullName: string;
  email: string;
  phoneNumber?: string;
  password: string;
}

export interface RefreshTokenRequest {
  refreshToken: string;
}

export interface LogoutRequest {
  refreshToken?: string;
}

// --- Patient DTOs ---

export interface PatientRequest {
  fullName: string;
  dateOfBirth?: string | null;
  age?: number | null;
  gender?: string | null;
  phoneNumber?: string | null;
  address?: string | null;
  patientIdentifier?: string | null;
}

export interface PatientResponse {
  id: string;
  fullName: string;
  dateOfBirth: string | null;
  age: number | null;
  gender: string | null;
  phoneNumber: string | null;
  address: string | null;
  patientIdentifier: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface PatientMatchResult {
  status: PatientMatchStatus;
  extractedPatientName: string | null;
  suggestedPatientId: string | null;
  candidates: PatientResponse[];
  message: string | null;
}

// --- Document DTOs ---

export interface DocumentResponse {
  id: string;
  patientId: string | null;
  originalFileName: string;
  fileType: string;
  fileSize: number;
  documentType: DocumentType;
  processingStatus: ProcessingStatus;
  uploadedAt: string;
  updatedAt: string;
}

export interface DocumentUploadResponse {
  documentId: string;
  extractionJobId: string;
  documentType: DocumentType;
  processingStatus: ProcessingStatus;
  jobStatus: ExtractionJobStatus;
  uploadedAt: string;
}

// --- Extraction DTOs ---

export interface ExtractionJobResponse {
  id: string;
  documentId: string;
  externalJobId: string | null;
  status: ExtractionJobStatus;
  retryCount: number;
  errorCode: string | null;
  errorMessage: string | null;
  startedAt: string | null;
  completedAt: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface ExtractedHospitalDto {
  name: string | null;
  address: string | null;
  city: string | null;
  state: string | null;
  country: string | null;
  pinCode: string | null;
  phoneNumber: string | null;
  email: string | null;
  website: string | null;
  confidence: number | null;
  evidence: string | null;
}

export interface ExtractedDoctorDto {
  name: string | null;
  qualifications: string | null;
  specialization: string | null;
  registrationNumber: string | null;
  signaturePresent: boolean | null;
  confidence: number | null;
  evidence: string | null;
}

export interface ExtractedPatientDto {
  name: string | null;
  age: number | null;
  dateOfBirth: string | null;
  gender: string | null;
  patientIdentifier: string | null;
  phoneNumber: string | null;
  address: string | null;
  confidence: number | null;
  evidence: string | null;
}

export interface ExtractedInvestigationDto {
  name: string | null;
  investigationType: string | null;
  instructions: string | null;
  confidence: number | null;
  evidence: string | null;
}

export interface ExtractedPrescriptionDto {
  prescriptionDate: string | null;
  diagnosis: string[];
  chiefComplaints: string[];
  symptoms: string[];
  clinicalNotes: string | null;
  advice: string | null;
  followUpDate: string | null;
  allergies: string[];
  investigations: ExtractedInvestigationDto[];
}

export interface ExtractedMedicineDto {
  originalName: string | null;
  normalizedName: string | null;
  brandName: string | null;
  genericName: string | null;
  strength: string | null;
  dosage: string | null;
  dosageForm: string | null;
  route: string | null;
  frequency: string | null;
  duration: string | null;
  quantity: string | null;
  timing: string | null;
  foodInstruction: string | null;
  specialInstructions: string | null;
  confidence: number | null;
  evidence: string | null;
}

export interface ExtractedVitalDto {
  type: string | null;
  value: number | null;
  unit: string | null;
  systolicValue: number | null;
  diastolicValue: number | null;
  measurementDate: string | null;
  confidence: number | null;
  evidence: string | null;
}

export interface ExtractionResponseDto {
  documentClassification: string | null;
  hospital: ExtractedHospitalDto | null;
  doctor: ExtractedDoctorDto | null;
  patient: ExtractedPatientDto | null;
  prescription: ExtractedPrescriptionDto | null;
  medicines: ExtractedMedicineDto[];
  vitals: ExtractedVitalDto[];
  overallConfidence: number | null;
  metadata: Record<string, unknown>;
}

export interface ExtractionReviewResponse {
  documentId: string;
  processingStatus: ProcessingStatus;
  job: ExtractionJobResponse;
  confirmed: boolean;
  confirmedAt: string | null;
  patientMatch: PatientMatchResult;
  extractedData: ExtractionResponseDto | null;
}

export interface ConfirmExtractionRequest {
  selectedPatientId?: string | null;
  newPatient?: PatientRequest | null;
  updatePatientInfo?: PatientRequest | null;
  confirmProfileSwitch: boolean;
  doctor?: {
    name?: string | null;
    qualifications?: string | null;
    specialization?: string | null;
    registrationNumber?: string | null;
    phoneNumber?: string | null;
    email?: string | null;
  } | null;
  hospital?: {
    name?: string | null;
    address?: string | null;
    city?: string | null;
    state?: string | null;
    country?: string | null;
    pinCode?: string | null;
    phoneNumber?: string | null;
    email?: string | null;
    website?: string | null;
  } | null;
  prescription?: {
    prescriptionDate?: string | null;
    diagnosisSummary?: string | null;
    chiefComplaints?: string | null;
    clinicalNotes?: string | null;
    advice?: string | null;
    followUpDate?: string | null;
  } | null;
  medicines: Array<{
    originalExtractedName?: string | null;
    normalizedName: string;
    brandName?: string | null;
    genericName?: string | null;
    strength?: string | null;
    dosageForm?: string | null;
    route?: string | null;
    dosage?: string | null;
    frequency?: string | null;
    duration?: string | null;
    quantity?: string | null;
    timing?: string | null;
    foodInstruction?: string | null;
    specialInstructions?: string | null;
    startDate?: string | null;
    endDate?: string | null;
  }>;
  vitals: Array<{
    vitalType: VitalType;
    value?: number | null;
    unit?: string | null;
    systolicValue?: number | null;
    diastolicValue?: number | null;
    measurementDate?: string | null;
  }>;
  diagnoses: Array<{
    name: string;
    description?: string | null;
  }>;
  investigations: Array<{
    name: string;
    investigationType?: string | null;
    instructions?: string | null;
  }>;
  confirmationStatus?: ConfirmationStatus;
}

export interface ConfirmExtractionResponse {
  documentId: string;
  patientId: string;
  prescriptionId: string | null;
  doctorId: string | null;
  hospitalId: string | null;
  medicationsCount: number;
  vitalsCount: number;
  diagnosesCount: number;
  investigationsCount: number;
  extractedPatientNamePreserved: string | null;
  confirmedAt: string;
}

// --- Medical Records DTOs ---

export interface PrescriptionResponse {
  id: string;
  patientId: string;
  documentId: string;
  doctorId: string | null;
  hospitalId: string | null;
  prescriptionDate: string | null;
  diagnosisSummary: string | null;
  followUpDate: string | null;
  confirmationStatus: ConfirmationStatus;
  createdAt: string;
}

export interface MedicationResponse {
  id: string;
  patientId: string;
  prescriptionId: string | null;
  originalExtractedName: string | null;
  normalizedName: string;
  brandName: string | null;
  genericName: string | null;
  strength: string | null;
  dosageForm: string | null;
  route: string | null;
  dosage: string | null;
  frequency: string | null;
  duration: string | null;
  quantity: string | null;
  timing: string | null;
  foodInstruction: string | null;
  specialInstructions: string | null;
  startDate: string | null;
  endDate: string | null;
  createdAt: string;
}

export interface VitalResponse {
  id: string;
  patientId: string;
  documentId: string | null;
  vitalType: VitalType;
  value: number | null;
  unit: string | null;
  systolicValue: number | null;
  diastolicValue: number | null;
  measurementDate: string | null;
  createdAt: string;
}

export interface VitalCreateRequest {
  patientId: string;
  vitalType: VitalType;
  value?: number | null;
  unit?: string | null;
  systolicValue?: number | null;
  diastolicValue?: number | null;
  measurementDate?: string | null;
}

export interface DiagnosisResponse {
  id: string;
  patientId: string;
  prescriptionId: string | null;
  name: string;
  description: string | null;
  createdAt: string;
}

export interface InvestigationResponse {
  id: string;
  patientId: string;
  prescriptionId: string | null;
  name: string;
  investigationType: string | null;
  instructions: string | null;
  createdAt: string;
}

export interface DoctorResponse {
  id: string;
  name: string;
  qualifications: string | null;
  specialization: string | null;
  registrationNumber: string | null;
  phoneNumber: string | null;
  email: string | null;
  createdAt: string;
}

export interface HospitalResponse {
  id: string;
  name: string;
  address: string | null;
  city: string | null;
  state: string | null;
  country: string | null;
  pinCode: string | null;
  phoneNumber: string | null;
  email: string | null;
  website: string | null;
  createdAt: string;
}

export interface PrescriptionDetailResponse {
  prescription: PrescriptionResponse;
  doctor: DoctorResponse | null;
  hospital: HospitalResponse | null;
  medications: MedicationResponse[];
  diagnoses: DiagnosisResponse[];
  investigations: InvestigationResponse[];
}
