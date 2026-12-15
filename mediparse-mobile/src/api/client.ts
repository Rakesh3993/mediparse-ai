import axios, { AxiosError } from 'axios';
import { APP_CONFIG } from '../config/constants';
import { env } from '../config/env';
import type { ApiResponse, NormalizedApiError } from './apiTypes';

export const apiClient = axios.create({
  baseURL: env.apiBaseUrl,
  timeout: APP_CONFIG.apiTimeoutMs,
  headers: {
    'Content-Type': 'application/json',
    Accept: 'application/json',
  },
});

export function normalizeApiError(error: unknown): NormalizedApiError {
  if (axios.isAxiosError(error)) {
    const axiosError = error as AxiosError<ApiResponse<unknown>>;
    if (!axiosError.response) {
      return {
        status: 0,
        code: 'NETWORK_ERROR',
        message: 'Unable to reach the server. Please check your connection.',
        isNetworkError: true,
      };
    }

    const { status, data } = axiosError.response;
    return {
      status,
      code: data?.errorCode ?? `HTTP_${status}`,
      message: data?.message ?? axiosError.message ?? 'An unexpected error occurred.',
      fieldErrors: data?.errors ?? undefined,
      isNetworkError: false,
    };
  }

  if (error instanceof Error) {
    return {
      status: 0,
      code: 'UNKNOWN_ERROR',
      message: error.message,
      isNetworkError: false,
    };
  }

  return {
    status: 0,
    code: 'UNKNOWN_ERROR',
    message: 'An unexpected error occurred.',
    isNetworkError: false,
  };
}
