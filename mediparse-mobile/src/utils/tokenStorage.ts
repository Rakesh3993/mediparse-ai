import * as SecureStore from 'expo-secure-store';
import { Platform } from 'react-native';
import { APP_CONFIG } from '../config/constants';

export interface StoredTokens {
  accessToken: string;
  refreshToken: string;
}

const isSecureStoreAvailable = Platform.OS !== 'web';

async function setItem(key: string, value: string): Promise<void> {
  if (!isSecureStoreAvailable) {
    return;
  }
  await SecureStore.setItemAsync(key, value);
}

async function getItem(key: string): Promise<string | null> {
  if (!isSecureStoreAvailable) {
    return null;
  }
  return SecureStore.getItemAsync(key);
}

async function deleteItem(key: string): Promise<void> {
  if (!isSecureStoreAvailable) {
    return;
  }
  await SecureStore.deleteItemAsync(key);
}

export const tokenStorage = {
  async saveTokens(tokens: StoredTokens): Promise<void> {
    await Promise.all([
      setItem(APP_CONFIG.secureStoreKeys.accessToken, tokens.accessToken),
      setItem(APP_CONFIG.secureStoreKeys.refreshToken, tokens.refreshToken),
    ]);
  },

  async getTokens(): Promise<StoredTokens | null> {
    const [accessToken, refreshToken] = await Promise.all([
      getItem(APP_CONFIG.secureStoreKeys.accessToken),
      getItem(APP_CONFIG.secureStoreKeys.refreshToken),
    ]);

    if (!accessToken || !refreshToken) {
      return null;
    }

    return { accessToken, refreshToken };
  },

  async clearTokens(): Promise<void> {
    await Promise.all([
      deleteItem(APP_CONFIG.secureStoreKeys.accessToken),
      deleteItem(APP_CONFIG.secureStoreKeys.refreshToken),
    ]);
  },
};
