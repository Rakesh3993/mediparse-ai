export const API_ENDPOINTS = {
  health: '/health',
  auth: {
    register: '/auth/register',
    login: '/auth/login',
    refresh: '/auth/refresh',
    logout: '/auth/logout',
  },
  users: {
    me: '/users/me',
  },
  patients: {
    base: '/patients',
    byId: (patientId: string) => `/patients/${patientId}`,
    prescriptions: (patientId: string) => `/patients/${patientId}/prescriptions`,
    medications: (patientId: string) => `/patients/${patientId}/medications`,
    vitals: (patientId: string) => `/patients/${patientId}/vitals`,
    diagnoses: (patientId: string) => `/patients/${patientId}/diagnoses`,
    investigations: (patientId: string) => `/patients/${patientId}/investigations`,
  },
  documents: {
    base: '/documents',
    upload: '/documents/upload',
    byId: (documentId: string) => `/documents/${documentId}`,
    file: (documentId: string) => `/documents/${documentId}/file`,
    extraction: (documentId: string) => `/documents/${documentId}/extraction`,
    confirm: (documentId: string) => `/documents/${documentId}/confirm`,
  },
  extractionJobs: {
    byId: (jobId: string) => `/extraction-jobs/${jobId}`,
  },
  prescriptions: {
    base: '/prescriptions',
    byId: (prescriptionId: string) => `/prescriptions/${prescriptionId}`,
  },
  medications: {
    base: '/medications',
  },
  vitals: {
    base: '/vitals',
  },
  doctors: {
    base: '/doctors',
    byId: (doctorId: string) => `/doctors/${doctorId}`,
  },
  hospitals: {
    base: '/hospitals',
    byId: (hospitalId: string) => `/hospitals/${hospitalId}`,
  },
} as const;
