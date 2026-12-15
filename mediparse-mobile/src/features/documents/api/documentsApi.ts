import { apiClient } from '../../../api/client';
import { API_ENDPOINTS } from '../../../api/endpoints';
import { APP_CONFIG } from '../../../config/constants';
import type {
  ApiResponse,
  ConfirmExtractionRequest,
  ConfirmExtractionResponse,
  DocumentResponse,
  DocumentType,
  DocumentUploadResponse,
  ExtractionJobResponse,
  ExtractionReviewResponse,
  PagedResponse,
} from '../../../api/apiTypes';

export interface UploadDocumentParams {
  uri: string;
  name: string;
  mimeType: string;
  documentType?: DocumentType;
  patientId?: string;
}

function unwrapResponse<T>(response: ApiResponse<T>, fallbackMessage: string): T {
  if (!response.success || !response.data) {
    throw new Error(response.message || fallbackMessage);
  }
  return response.data;
}

export const documentsApi = {
  async uploadDocument({
    uri,
    name,
    mimeType,
    documentType = 'PRESCRIPTION',
    patientId,
  }: UploadDocumentParams): Promise<DocumentUploadResponse> {
    const formData = new FormData();
    formData.append('file', {
      uri,
      name,
      type: mimeType,
    } as unknown as Blob);

    const { data } = await apiClient.post<ApiResponse<DocumentUploadResponse>>(
      API_ENDPOINTS.documents.upload,
      formData,
      {
        timeout: APP_CONFIG.uploadTimeoutMs,
        headers: {
          'Content-Type': 'multipart/form-data',
        },
        params: {
          documentType,
          ...(patientId ? { patientId } : {}),
        },
      }
    );

    return unwrapResponse(data, 'Failed to upload document');
  },

  async getExtractionJob(jobId: string): Promise<ExtractionJobResponse> {
    const { data } = await apiClient.get<ApiResponse<ExtractionJobResponse>>(
      API_ENDPOINTS.extractionJobs.byId(jobId)
    );
    return unwrapResponse(data, 'Failed to fetch extraction status');
  },

  async getDocumentExtraction(
    documentId: string
  ): Promise<ExtractionReviewResponse> {
    const { data } = await apiClient.get<ApiResponse<ExtractionReviewResponse>>(
      API_ENDPOINTS.documents.extraction(documentId)
    );
    return unwrapResponse(data, 'Failed to load extracted prescription data');
  },

  async listDocuments(params?: {
    patientId?: string;
    documentType?: DocumentType;
    page?: number;
    size?: number;
  }): Promise<PagedResponse<DocumentResponse>> {
    const { data } = await apiClient.get<
      ApiResponse<PagedResponse<DocumentResponse>>
    >(API_ENDPOINTS.documents.base, { params });
    return unwrapResponse(data, 'Failed to load documents');
  },

  async confirmExtraction(
    documentId: string,
    payload: ConfirmExtractionRequest
  ): Promise<ConfirmExtractionResponse> {
    const { data } = await apiClient.post<ApiResponse<ConfirmExtractionResponse>>(
      API_ENDPOINTS.documents.confirm(documentId),
      payload
    );
    return unwrapResponse(data, 'Failed to confirm extracted prescription');
  },
};
