import React, { useState } from 'react';
import {
  KeyboardAvoidingView,
  Platform,
  ScrollView,
  StyleSheet,
  Text,
  View,
} from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';
import type { NativeStackScreenProps } from '@react-navigation/native-stack';
import { useMutation } from '@tanstack/react-query';
import { z } from 'zod';
import { normalizeApiError } from '../../../api/client';
import { PrimaryButton, SecondaryButton } from '../../../components';
import { APP_CONFIG } from '../../../config/constants';
import { borderRadius, colors, spacing, typography } from '../../../config/theme';
import type { AuthStackParamList } from '../../../navigation/navigationTypes';
import { useAuthStore } from '../../../store/authStore';
import { authApi } from '../api/authApi';
import { AuthTextInput } from '../components/AuthTextInput';

type Props = NativeStackScreenProps<AuthStackParamList, 'Login'>;

const loginSchema = z.object({
  email: z.string().trim().min(1, 'Email is required').email('Invalid email format'),
  password: z.string().min(1, 'Password is required'),
});

export const LoginScreen: React.FC<Props> = ({ navigation }) => {
  const setSession = useAuthStore((state) => state.setSession);

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [formError, setFormError] = useState<string | null>(null);

  const loginMutation = useMutation({
    mutationFn: authApi.login,
    onSuccess: async (auth) => {
      await setSession({
        user: auth.user,
        accessToken: auth.accessToken,
        refreshToken: auth.refreshToken,
      });
    },
    onError: (error) => {
      const normalized = normalizeApiError(error);
      setFormError(normalized.message);
      if (normalized.fieldErrors) {
        setFieldErrors(normalized.fieldErrors);
      }
    },
  });

  const handleLogin = () => {
    setFormError(null);
    const parsed = loginSchema.safeParse({ email, password });
    if (!parsed.success) {
      const nextErrors: Record<string, string> = {};
      for (const issue of parsed.error.issues) {
        const key = String(issue.path[0] ?? 'form');
        if (!nextErrors[key]) {
          nextErrors[key] = issue.message;
        }
      }
      setFieldErrors(nextErrors);
      return;
    }

    setFieldErrors({});
    loginMutation.mutate(parsed.data);
  };

  return (
    <SafeAreaView style={styles.container}>
      <KeyboardAvoidingView
        style={styles.flex}
        behavior={Platform.OS === 'ios' ? 'padding' : undefined}
      >
        <ScrollView
          contentContainerStyle={styles.content}
          keyboardShouldPersistTaps="handled"
        >
          <Text style={styles.brand}>{APP_CONFIG.name}</Text>
          <Text style={styles.title}>Sign In</Text>
          <Text style={styles.subtitle}>
            Sign in with your account credentials to access your medical records.
          </Text>

          {formError ? (
            <View style={styles.errorBanner}>
              <Text style={styles.errorBannerText}>{formError}</Text>
            </View>
          ) : null}

          <AuthTextInput
            label="Email"
            value={email}
            onChangeText={(value) => {
              setEmail(value);
              if (fieldErrors.email) {
                setFieldErrors((prev) => ({ ...prev, email: '' }));
              }
            }}
            placeholder="you@example.com"
            autoCapitalize="none"
            autoComplete="email"
            keyboardType="email-address"
            textContentType="emailAddress"
            error={fieldErrors.email || undefined}
          />

          <AuthTextInput
            label="Password"
            value={password}
            onChangeText={(value) => {
              setPassword(value);
              if (fieldErrors.password) {
                setFieldErrors((prev) => ({ ...prev, password: '' }));
              }
            }}
            placeholder="Enter your password"
            isPassword
            autoCapitalize="none"
            autoComplete="password"
            textContentType="password"
            error={fieldErrors.password || undefined}
          />

          <View style={styles.actions}>
            <PrimaryButton
              title="Sign In"
              onPress={handleLogin}
              loading={loginMutation.isPending}
            />
            <SecondaryButton
              title="Create Account"
              onPress={() => navigation.navigate('Register')}
              disabled={loginMutation.isPending}
              style={styles.secondaryBtn}
            />
            <SecondaryButton
              title="Forgot Password"
              onPress={() => navigation.navigate('ForgotPassword')}
              disabled={loginMutation.isPending}
              style={styles.secondaryBtn}
            />
          </View>
        </ScrollView>
      </KeyboardAvoidingView>
    </SafeAreaView>
  );
};

const styles = StyleSheet.create({
  flex: {
    flex: 1,
  },
  container: {
    flex: 1,
    backgroundColor: colors.background,
  },
  content: {
    flexGrow: 1,
    justifyContent: 'center',
    padding: spacing.lg,
  },
  brand: {
    ...typography.label,
    color: colors.primary,
    textTransform: 'uppercase',
    marginBottom: spacing.xs,
  },
  title: {
    ...typography.h1,
    marginBottom: spacing.sm,
  },
  subtitle: {
    ...typography.body,
    color: colors.textSecondary,
    marginBottom: spacing.lg,
  },
  errorBanner: {
    backgroundColor: colors.errorSoft,
    borderRadius: borderRadius.md,
    padding: spacing.md,
    marginBottom: spacing.md,
  },
  errorBannerText: {
    ...typography.caption,
    color: colors.error,
  },
  actions: {
    marginTop: spacing.sm,
    gap: spacing.sm,
  },
  secondaryBtn: {
    marginTop: spacing.xs,
  },
});
