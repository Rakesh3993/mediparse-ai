import { apiClient } from '../../../api/client';
import { API_ENDPOINTS } from '../../../api/endpoints';
import type {
  ApiResponse,
  AuthResponse,
  LoginRequest,
  LogoutRequest,
  RegisterRequest,
  UserResponse,
} from '../../../api/apiTypes';

function unwrapResponse<T>(response: ApiResponse<T>, fallbackMessage: string): T {
  if (!response.success || !response.data) {
    throw new Error(response.message || fallbackMessage);
  }
  return response.data;
}

export const authApi = {
  async login(payload: LoginRequest): Promise<AuthResponse> {
    const { data } = await apiClient.post<ApiResponse<AuthResponse>>(
      API_ENDPOINTS.auth.login,
      {
        email: payload.email.trim().toLowerCase(),
        password: payload.password,
      }
    );
    return unwrapResponse(data, 'Login failed');
  },

  async register(payload: RegisterRequest): Promise<AuthResponse> {
    const trimmedPhone = payload.phoneNumber?.trim();
    const { data } = await apiClient.post<ApiResponse<AuthResponse>>(
      API_ENDPOINTS.auth.register,
      {
        fullName: payload.fullName.trim(),
        email: payload.email.trim().toLowerCase(),
        ...(trimmedPhone ? { phoneNumber: trimmedPhone } : {}),
        password: payload.password,
      }
    );
    return unwrapResponse(data, 'Registration failed');
  },

  async logout(payload?: LogoutRequest): Promise<void> {
    await apiClient.post<ApiResponse<null>>(
      API_ENDPOINTS.auth.logout,
      payload ?? {}
    );
  },

  async getCurrentUser(): Promise<UserResponse> {
    const { data } = await apiClient.get<ApiResponse<UserResponse>>(
      API_ENDPOINTS.users.me
    );
    return unwrapResponse(data, 'Failed to load user profile');
  },
};
