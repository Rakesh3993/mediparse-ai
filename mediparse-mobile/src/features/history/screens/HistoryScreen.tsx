import React from 'react';
import { StyleSheet, View } from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';
import { AppHeader, EmptyState } from '../../../components';
import { colors } from '../../../config/theme';

export const HistoryScreen: React.FC = () => {
  return (
    <SafeAreaView style={styles.container} edges={['top']}>
      <AppHeader title="History" subtitle="Medical records" />
      <View style={styles.content}>
        <EmptyState
          icon="time-outline"
          title="Document & Record History"
          description="Uploaded documents, extraction status, and confirmed records will be implemented in Phase 8."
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
    justifyContent: 'center',
  },
});
