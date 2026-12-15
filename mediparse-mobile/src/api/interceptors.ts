import axios, { AxiosError, InternalAxiosRequestConfig } from 'axios';
import { env } from '../config/env';
import { useAuthStore } from '../store/authStore';
import type { ApiResponse, AuthResponse } from './apiTypes';
import { apiClient } from './client';
import { API_ENDPOINTS } from './endpoints';

interface RetryableRequestConfig extends InternalAxiosRequestConfig {
  _retry?: boolean;
}

let isConfigured = false;
let refreshPromise: Promise<string | null> | null = null;

const AUTH_EXEMPT_PATHS = [
  API_ENDPOINTS.auth.login,
  API_ENDPOINTS.auth.register,
  API_ENDPOINTS.auth.refresh,
];

async function performTokenRefresh(): Promise<string | null> {
  const { refreshToken, updateTokens, clearSession } = useAuthStore.getState();
  if (!refreshToken) {
    await clearSession();
    return null;
  }

  try {
    const response = await axios.post<ApiResponse<AuthResponse>>(
      `${env.apiBaseUrl}${API_ENDPOINTS.auth.refresh}`,
      { refreshToken },
      {
        headers: {
          'Content-Type': 'application/json',
          Accept: 'application/json',
        },
      }
    );

    const authData = response.data.data;
    if (!authData?.accessToken || !authData?.refreshToken) {
      await clearSession();
      return null;
    }

    await updateTokens(authData.accessToken, authData.refreshToken);
    return authData.accessToken;
  } catch {
    await clearSession();
    return null;
  }
}

export function setupApiInterceptors(): void {
  if (isConfigured) {
    return;
  }
  isConfigured = true;

  apiClient.interceptors.request.use(
    (config) => {
      const requestUrl = config.url ?? '';
      const isAuthExempt = AUTH_EXEMPT_PATHS.some((path) =>
        requestUrl.includes(path)
      );

      if (!isAuthExempt) {
        const { accessToken } = useAuthStore.getState();
        if (accessToken) {
          config.headers.Authorization = `Bearer ${accessToken}`;
        }
      }

      return config;
    },
    (error) => Promise.reject(error)
  );

  apiClient.interceptors.response.use(
    (response) => response,
    async (error: AxiosError) => {
      const originalRequest = error.config as RetryableRequestConfig | undefined;
      if (!originalRequest) {
        return Promise.reject(error);
      }

      const requestUrl = originalRequest.url ?? '';
      const isRefreshRequest = requestUrl.includes(API_ENDPOINTS.auth.refresh);
      const isLoginOrRegister =
        requestUrl.includes(API_ENDPOINTS.auth.login) ||
        requestUrl.includes(API_ENDPOINTS.auth.register);

      if (
        error.response?.status === 401 &&
        !originalRequest._retry &&
        !isRefreshRequest &&
        !isLoginOrRegister
      ) {
        originalRequest._retry = true;

        if (!refreshPromise) {
          refreshPromise = performTokenRefresh().finally(() => {
            refreshPromise = null;
          });
        }

        const newAccessToken = await refreshPromise;
        if (newAccessToken) {
          originalRequest.headers.Authorization = `Bearer ${newAccessToken}`;
          return apiClient(originalRequest);
        }
      }

      return Promise.reject(error);
    }
  );
}
