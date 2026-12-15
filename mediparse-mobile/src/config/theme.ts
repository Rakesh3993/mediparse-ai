import { Platform, TextStyle, ViewStyle } from 'react-native';

export const colors = {
  // Brand & Primary
  navy: '#0B2545',
  primary: '#0F62FE',
  primaryDark: '#0043CE',
  primarySoft: '#EDF4FF',
  teal: '#007C91',
  tealSoft: '#E6F4F6',

  // Backgrounds & Surfaces
  background: '#F6F8FB',
  surface: '#FFFFFF',
  surfaceMuted: '#F0F4F8',

  // Typography
  textPrimary: '#0B2545',
  textSecondary: '#4A5568',
  textMuted: '#718096',
  textOnPrimary: '#FFFFFF',

  // Borders & Dividers
  border: '#E2E8F0',
  borderStrong: '#CBD5E1',

  // Semantic Status
  success: '#198754',
  successSoft: '#E9F7EF',
  warning: '#D97706',
  warningSoft: '#FEF3C7',
  error: '#DC2626',
  errorSoft: '#FEE2E2',
  info: '#0284C7',
  infoSoft: '#E0F2FE',
} as const;

export const spacing = {
  xs: 4,
  sm: 8,
  md: 16,
  lg: 24,
  xl: 32,
  xxl: 40,
} as const;

export const borderRadius = {
  sm: 6,
  md: 12,
  lg: 16,
  xl: 24,
  full: 9999,
} as const;

export const typography: Record<string, TextStyle> = {
  h1: {
    fontSize: 26,
    fontWeight: '700',
    lineHeight: 32,
    color: colors.textPrimary,
  },
  h2: {
    fontSize: 20,
    fontWeight: '700',
    lineHeight: 26,
    color: colors.textPrimary,
  },
  h3: {
    fontSize: 17,
    fontWeight: '600',
    lineHeight: 23,
    color: colors.textPrimary,
  },
  body: {
    fontSize: 15,
    fontWeight: '400',
    lineHeight: 22,
    color: colors.textPrimary,
  },
  bodyMedium: {
    fontSize: 15,
    fontWeight: '500',
    lineHeight: 22,
    color: colors.textPrimary,
  },
  caption: {
    fontSize: 13,
    fontWeight: '400',
    lineHeight: 18,
    color: colors.textSecondary,
  },
  label: {
    fontSize: 12,
    fontWeight: '600',
    lineHeight: 16,
    letterSpacing: 0.4,
    color: colors.textSecondary,
  },
};

export const shadows: Record<'sm' | 'md', ViewStyle> = {
  sm: Platform.select<ViewStyle>({
    ios: {
      shadowColor: '#0B2545',
      shadowOffset: { width: 0, height: 1 },
      shadowOpacity: 0.06,
      shadowRadius: 3,
    },
    android: {
      elevation: 1,
    },
    default: {},
  }) ?? {},
  md: Platform.select<ViewStyle>({
    ios: {
      shadowColor: '#0B2545',
      shadowOffset: { width: 0, height: 4 },
      shadowOpacity: 0.08,
      shadowRadius: 8,
    },
    android: {
      elevation: 3,
    },
    default: {},
  }) ?? {},
};

export const cardStyle: ViewStyle = {
  backgroundColor: colors.surface,
  borderRadius: borderRadius.md,
  borderWidth: 1,
  borderColor: colors.border,
  padding: spacing.md,
  ...shadows.sm,
};

export const theme = {
  colors,
  spacing,
  borderRadius,
  typography,
  shadows,
  cardStyle,
} as const;
