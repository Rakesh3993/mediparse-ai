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
import { AppHeader, PrimaryButton, SecondaryButton } from '../../../components';
import { borderRadius, colors, spacing, typography } from '../../../config/theme';
import type { AuthStackParamList } from '../../../navigation/navigationTypes';
import { useAuthStore } from '../../../store/authStore';
import { authApi } from '../api/authApi';
import { AuthTextInput } from '../components/AuthTextInput';

type Props = NativeStackScreenProps<AuthStackParamList, 'Register'>;

const registerSchema = z.object({
  fullName: z
    .string()
    .trim()
    .min(1, 'Full name is required')
    .max(150, 'Full name must not exceed 150 characters'),
  email: z
    .string()
    .trim()
    .min(1, 'Email is required')
    .email('Invalid email format')
    .max(255, 'Email must not exceed 255 characters'),
  phoneNumber: z
    .string()
    .trim()
    .max(30, 'Phone number must not exceed 30 characters')
    .optional(),
  password: z
    .string()
    .min(8, 'Password must be at least 8 characters')
    .max(128, 'Password must not exceed 128 characters'),
});

export const RegisterScreen: React.FC<Props> = ({ navigation }) => {
  const setSession = useAuthStore((state) => state.setSession);

  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [phoneNumber, setPhoneNumber] = useState('');
  const [password, setPassword] = useState('');
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [formError, setFormError] = useState<string | null>(null);

  const registerMutation = useMutation({
    mutationFn: authApi.register,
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

  const handleRegister = () => {
    setFormError(null);
    const parsed = registerSchema.safeParse({
      fullName,
      email,
      phoneNumber: phoneNumber.trim() || undefined,
      password,
    });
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
    registerMutation.mutate(parsed.data);
  };

  return (
    <SafeAreaView style={styles.container}>
      <AppHeader title="Create Account" onBack={() => navigation.goBack()} />
      <KeyboardAvoidingView
        style={styles.flex}
        behavior={Platform.OS === 'ios' ? 'padding' : undefined}
      >
        <ScrollView
          contentContainerStyle={styles.content}
          keyboardShouldPersistTaps="handled"
        >
          <Text style={styles.subtitle}>
            Create your account to securely store and manage your medical documents.
          </Text>

          {formError ? (
            <View style={styles.errorBanner}>
              <Text style={styles.errorBannerText}>{formError}</Text>
            </View>
          ) : null}

          <AuthTextInput
            label="Full Name"
            value={fullName}
            onChangeText={(value) => {
              setFullName(value);
              if (fieldErrors.fullName) {
                setFieldErrors((prev) => ({ ...prev, fullName: '' }));
              }
            }}
            placeholder="Jane Doe"
            autoCapitalize="words"
            autoComplete="name"
            textContentType="name"
            error={fieldErrors.fullName || undefined}
          />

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
            label="Phone Number (Optional)"
            value={phoneNumber}
            onChangeText={(value) => {
              setPhoneNumber(value);
              if (fieldErrors.phoneNumber) {
                setFieldErrors((prev) => ({ ...prev, phoneNumber: '' }));
              }
            }}
            placeholder="+1 555 123 4567"
            keyboardType="phone-pad"
            autoComplete="tel"
            textContentType="telephoneNumber"
            error={fieldErrors.phoneNumber || undefined}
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
            placeholder="Minimum 8 characters"
            isPassword
            autoCapitalize="none"
            autoComplete="new-password"
            textContentType="newPassword"
            error={fieldErrors.password || undefined}
          />

          <View style={styles.actions}>
            <PrimaryButton
              title="Create Account"
              onPress={handleRegister}
              loading={registerMutation.isPending}
            />
            <SecondaryButton
              title="Back to Sign In"
              onPress={() => navigation.goBack()}
              disabled={registerMutation.isPending}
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
});
