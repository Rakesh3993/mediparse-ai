import React from 'react';
import { StyleSheet, Text, View } from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';
import { LoadingIndicator } from '../../../components';
import { APP_CONFIG } from '../../../config/constants';
import { colors, spacing, typography } from '../../../config/theme';

export const SplashScreen: React.FC = () => {
  return (
    <SafeAreaView style={styles.container}>
      <View style={styles.content}>
        <Text style={styles.title}>{APP_CONFIG.name}</Text>
        <Text style={styles.tagline}>{APP_CONFIG.tagline}</Text>
        <View style={styles.loaderWrap}>
          <LoadingIndicator message="Restoring session..." />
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
    alignItems: 'center',
    justifyContent: 'center',
    paddingHorizontal: spacing.lg,
  },
  title: {
    ...typography.h1,
    color: colors.navy,
  },
  tagline: {
    ...typography.caption,
    marginTop: spacing.xs,
    textAlign: 'center',
  },
  loaderWrap: {
    marginTop: spacing.xl,
  },
});
