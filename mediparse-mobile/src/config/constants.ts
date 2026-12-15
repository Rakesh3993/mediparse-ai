export const APP_CONFIG = {
  name: 'MediParse AI',
  tagline: 'Transform Medical Documents into Structured Intelligence.',
  apiTimeoutMs: 30_000,
  uploadTimeoutMs: 60_000,
  extractionPollIntervalMs: 2_500,
  maxPollNetworkRetries: 5,
  maxFileSizeBytes: 25 * 1024 * 1024, // 25 MB (matches Spring Boot multipart limit)
  supportedImageMimeTypes: ['image/jpeg', 'image/jpg', 'image/png'] as const,
  supportedDocumentMimeTypes: ['application/pdf'] as const,
  secureStoreKeys: {
    accessToken: 'mediparse_access_token',
    refreshToken: 'mediparse_refresh_token',
  },
} as const;
