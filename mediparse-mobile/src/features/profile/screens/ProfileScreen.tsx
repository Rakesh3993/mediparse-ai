import React, { useEffect, useState } from 'react';
import { StyleSheet, Text, View } from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';
import { useQuery } from '@tanstack/react-query';
import { normalizeApiError } from '../../../api/client';
import {
  AppHeader,
  ErrorState,
  LoadingIndicator,
  PrimaryButton,
} from '../../../components';
import { borderRadius, colors, spacing, typography } from '../../../config/theme';
import { useAuthStore } from '../../../store/authStore';
import { authApi } from '../../auth/api/authApi';

export const ProfileScreen: React.FC = () => {
  const user = useAuthStore((state) => state.user);
  const refreshToken = useAuthStore((state) => state.refreshToken);
  const setUser = useAuthStore((state) => state.setUser);
  const clearSession = useAuthStore((state) => state.clearSession);

  const [isLoggingOut, setIsLoggingOut] = useState(false);

  const meQuery = useQuery({
    queryKey: ['users', 'me'],
    queryFn: authApi.getCurrentUser,
    enabled: !user,
  });

  useEffect(() => {
    if (meQuery.data) {
      setUser(meQuery.data);
    }
  }, [meQuery.data, setUser]);

  const handleLogout = async () => {
    setIsLoggingOut(true);
    try {
      await authApi.logout(refreshToken ? { refreshToken } : undefined);
    } catch {
      // Clear local session even if the server is unreachable
    } finally {
      await clearSession();
      setIsLoggingOut(false);
    }
  };

  const activeUser = user ?? meQuery.data;

  return (
    <SafeAreaView style={styles.container} edges={['top']}>
      <AppHeader title="Profile" subtitle="Account settings" />
      <View style={styles.content}>
        {!activeUser && meQuery.isLoading ? (
          <LoadingIndicator message="Loading profile..." />
        ) : !activeUser && meQuery.isError ? (
          <ErrorState
            message={normalizeApiError(meQuery.error).message}
            onRetry={() => void meQuery.refetch()}
          />
        ) : (
          <View style={styles.card}>
            <Text style={styles.label}>Full Name</Text>
            <Text style={styles.value}>{activeUser?.fullName ?? '-'}</Text>

            <Text style={styles.label}>Email</Text>
            <Text style={styles.value}>{activeUser?.email ?? '-'}</Text>

            {activeUser?.phoneNumber ? (
              <>
                <Text style={styles.label}>Phone Number</Text>
                <Text style={styles.value}>{activeUser.phoneNumber}</Text>
              </>
            ) : null}
          </View>
        )}

        <View style={styles.actions}>
          <PrimaryButton
            title="Sign Out"
            onPress={() => void handleLogout()}
            loading={isLoggingOut}
          />
        </View>
      </View>
    </SafeAreaView>
  );
};

const styles = StyleSheet.create({
  container: {
    flex: 1,
    backgroundColor: colors.background,
  },
  content: {
    flex: 1,
    padding: spacing.lg,
    justifyContent: 'space-between',
  },
  card: {
    backgroundColor: colors.surface,
    borderRadius: borderRadius.md,
    borderWidth: 1,
    borderColor: colors.border,
    padding: spacing.lg,
  },
  label: {
    ...typography.label,
    marginTop: spacing.sm,
  },
  value: {
    ...typography.bodyMedium,
    marginTop: spacing.xs,
    marginBottom: spacing.sm,
  },
  actions: {
    paddingBottom: spacing.md,
  },
});
