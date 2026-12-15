import React from 'react';
import { StyleSheet, Text, View } from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';
import { AppHeader, EmptyState } from '../../../components';
import { APP_CONFIG } from '../../../config/constants';
import { colors, spacing, typography } from '../../../config/theme';

export const HomeScreen: React.FC = () => {
  return (
    <SafeAreaView style={styles.container} edges={['top']}>
      <AppHeader title={APP_CONFIG.name} subtitle="Dashboard" />
      <View style={styles.content}>
        <Text style={styles.tagline}>{APP_CONFIG.tagline}</Text>
        <EmptyState
          icon="medkit-outline"
          title="Dashboard Ready"
          description="Home dashboard, quick actions, and live backend summaries will be wired in Phase 3."
        />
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
    padding: spacing.md,
    justifyContent: 'center',
  },
  tagline: {
    ...typography.caption,
    textAlign: 'center',
    marginBottom: spacing.md,
  },
});
