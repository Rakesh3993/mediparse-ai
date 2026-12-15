import React from 'react';
import { StyleSheet, View } from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';
import { AppHeader, EmptyState } from '../../../components';
import { colors } from '../../../config/theme';

export const PatientsScreen: React.FC = () => {
  return (
    <SafeAreaView style={styles.container} edges={['top']}>
      <AppHeader title="Patients" subtitle="Patient profiles" />
      <View style={styles.content}>
        <EmptyState
          icon="people-outline"
          title="Patient Profiles"
          description="Patient list, creation, editing, and clinical records will be implemented in Phase 3."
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
