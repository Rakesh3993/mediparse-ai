import { Platform } from 'react-native';

const DEFAULT_LOCALHOST_URL = 'http://localhost:8080/api/v1';
const DEFAULT_ANDROID_EMULATOR_URL = 'http://10.0.2.2:8080/api/v1';

function normalizeBaseUrl(rawUrl: string): string {
  const trimmed = rawUrl.trim().replace(/\/+$/, '');
  if (trimmed.endsWith('/api/v1')) {
    return trimmed;
  }
  return `${trimmed}/api/v1`;
}

function resolveApiBaseUrl(): string {
  const configured = process.env.EXPO_PUBLIC_API_BASE_URL;
  if (configured && configured.trim().length > 0) {
    return normalizeBaseUrl(configured);
  }

  if (Platform.OS === 'android') {
    return DEFAULT_ANDROID_EMULATOR_URL;
  }

  return DEFAULT_LOCALHOST_URL;
}

export const env = {
  apiBaseUrl: resolveApiBaseUrl(),
  isDev: __DEV__,
} as const;
