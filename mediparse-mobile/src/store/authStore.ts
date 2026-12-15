import { create } from 'zustand';
import type { UserResponse } from '../api/apiTypes';
import { tokenStorage } from '../utils/tokenStorage';

interface AuthState {
  user: UserResponse | null;
  accessToken: string | null;
  refreshToken: string | null;
  isAuthenticated: boolean;
  isHydrated: boolean;
  setSession: (params: {
    user: UserResponse;
    accessToken: string;
    refreshToken: string;
  }) => Promise<void>;
  updateTokens: (accessToken: string, refreshToken: string) => Promise<void>;
  setUser: (user: UserResponse) => void;
  clearSession: () => Promise<void>;
  hydrateSession: () => Promise<void>;
}

export const useAuthStore = create<AuthState>((set) => ({
  user: null,
  accessToken: null,
  refreshToken: null,
  isAuthenticated: false,
  isHydrated: false,

  setSession: async ({ user, accessToken, refreshToken }) => {
    await tokenStorage.saveTokens({ accessToken, refreshToken });
    set({
      user,
      accessToken,
      refreshToken,
      isAuthenticated: true,
      isHydrated: true,
    });
  },

  updateTokens: async (accessToken, refreshToken) => {
    await tokenStorage.saveTokens({ accessToken, refreshToken });
    set({
      accessToken,
      refreshToken,
      isAuthenticated: true,
    });
  },

  setUser: (user) => {
    set({ user });
  },

  clearSession: async () => {
    await tokenStorage.clearTokens();
    set({
      user: null,
      accessToken: null,
      refreshToken: null,
      isAuthenticated: false,
      isHydrated: true,
    });
  },

  hydrateSession: async () => {
    try {
      const tokens = await tokenStorage.getTokens();
      if (tokens) {
        set({
          accessToken: tokens.accessToken,
          refreshToken: tokens.refreshToken,
          isAuthenticated: true,
          isHydrated: true,
        });
        return;
      }
    } catch {
      await tokenStorage.clearTokens();
    }
    set({
      user: null,
      accessToken: null,
      refreshToken: null,
      isAuthenticated: false,
      isHydrated: true,
    });
  },
}));
