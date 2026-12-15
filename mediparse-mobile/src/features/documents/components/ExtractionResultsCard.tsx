import React from 'react';
import { StyleSheet, Text, View } from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import type { ExtractionReviewResponse } from '../../../api/apiTypes';
import { PrimaryButton, SecondaryButton, StatusBadge } from '../../../components';
import { borderRadius, colors, spacing, typography } from '../../../config/theme';

interface ExtractionResultsCardProps {
  review: ExtractionReviewResponse;
  onConfirm: () => void;
  isConfirming: boolean;
  onReset: () => void;
}

function joinNonEmpty(parts: Array<string | number | null | undefined>, sep = ', '): string {
  return parts
    .filter((p): p is string | number => p !== null && p !== undefined && String(p).trim() !== '')
    .map((p) => String(p).trim())
    .join(sep);
}

export const ExtractionResultsCard: React.FC<ExtractionResultsCardProps> = ({
  review,
  onConfirm,
  isConfirming,
  onReset,
}) => {
  const { extractedData, patientMatch, confirmed } = review;

  if (!extractedData) {
    return (
      <View style={styles.card}>
        <Text style={styles.sectionTitle}>Extraction Complete</Text>
        <Text style={styles.mutedText}>
          No structured prescription fields were returned for this document.
        </Text>
        <SecondaryButton title="Scan Another" onPress={onReset} style={styles.topGap} />
      </View>
    );
  }

  const confidencePct =
    extractedData.overallConfidence != null
      ? `${Math.round(extractedData.overallConfidence * 100)}% confidence`
      : 'Extracted';

  const hospitalAddress = extractedData.hospital
    ? joinNonEmpty([
        extractedData.hospital.address,
        extractedData.hospital.city,
        extractedData.hospital.state,
        extractedData.hospital.pinCode,
        extractedData.hospital.country,
      ])
    : '';

  const hospitalContact = extractedData.hospital
    ? joinNonEmpty(
        [
          extractedData.hospital.phoneNumber,
          extractedData.hospital.email,
          extractedData.hospital.website,
        ],
        ' • '
      )
    : '';

  const doctorMeta = extractedData.doctor
    ? joinNonEmpty(
        [
          extractedData.doctor.qualifications,
          extractedData.doctor.specialization,
          extractedData.doctor.registrationNumber
            ? `Reg: ${extractedData.doctor.registrationNumber}`
            : null,
          extractedData.doctor.signaturePresent === true ? 'Signed' : null,
        ],
        ' • '
      )
    : '';

  const patientDemographics = extractedData.patient
    ? joinNonEmpty(
        [
          extractedData.patient.age != null ? `${extractedData.patient.age} yrs` : null,
          extractedData.patient.gender,
          extractedData.patient.dateOfBirth
            ? `DOB: ${extractedData.patient.dateOfBirth}`
            : null,
          extractedData.patient.patientIdentifier
            ? `ID: ${extractedData.patient.patientIdentifier}`
            : null,
        ],
        ' • '
      )
    : '';

  const patientContact = extractedData.patient
    ? joinNonEmpty(
        [extractedData.patient.phoneNumber, extractedData.patient.address],
        ' • '
      )
    : '';

  const rx = extractedData.prescription;

  return (
    <View style={styles.card}>
      <View style={styles.headerRow}>
        <View style={styles.headerLeft}>
          <Ionicons name="document-text-outline" size={20} color={colors.primary} />
          <Text style={styles.title}>Extracted Prescription</Text>
        </View>
        <StatusBadge
          label={confirmed ? 'Confirmed' : confidencePct}
          variant={confirmed ? 'success' : 'info'}
        />
      </View>

      {extractedData.hospital &&
      (extractedData.hospital.name || hospitalAddress || hospitalContact) ? (
        <View style={styles.section}>
          <Text style={styles.label}>Hospital / Clinic</Text>
          {extractedData.hospital.name ? (
            <Text style={styles.value}>{extractedData.hospital.name}</Text>
          ) : null}
          {hospitalAddress ? <Text style={styles.mutedText}>{hospitalAddress}</Text> : null}
          {hospitalContact ? <Text style={styles.mutedText}>{hospitalContact}</Text> : null}
        </View>
      ) : null}

      {extractedData.doctor && (extractedData.doctor.name || doctorMeta) ? (
        <View style={styles.section}>
          <Text style={styles.label}>Doctor</Text>
          {extractedData.doctor.name ? (
            <Text style={styles.value}>{extractedData.doctor.name}</Text>
          ) : null}
          {doctorMeta ? <Text style={styles.mutedText}>{doctorMeta}</Text> : null}
        </View>
      ) : null}

      {extractedData.patient?.name ||
      patientMatch.extractedPatientName ||
      patientDemographics ? (
        <View style={styles.section}>
          <Text style={styles.label}>Patient</Text>
          <Text style={styles.value}>
            {extractedData.patient?.name ??
              patientMatch.extractedPatientName ??
              'Unnamed Patient'}
          </Text>
          {patientDemographics ? (
            <Text style={styles.mutedText}>{patientDemographics}</Text>
          ) : null}
          {patientContact ? <Text style={styles.mutedText}>{patientContact}</Text> : null}
          {patientMatch.message ? (
            <Text style={styles.mutedText}>{patientMatch.message}</Text>
          ) : null}
        </View>
      ) : null}

      {rx?.prescriptionDate ? (
        <View style={styles.section}>
          <Text style={styles.label}>Prescription Date</Text>
          <Text style={styles.value}>{rx.prescriptionDate}</Text>
        </View>
      ) : null}

      {rx?.diagnosis?.length ? (
        <View style={styles.section}>
          <Text style={styles.label}>Diagnosis</Text>
          <Text style={styles.value}>{rx.diagnosis.join(', ')}</Text>
        </View>
      ) : null}

      {rx?.chiefComplaints?.length ? (
        <View style={styles.section}>
          <Text style={styles.label}>Chief Complaints</Text>
          <Text style={styles.value}>{rx.chiefComplaints.join(', ')}</Text>
        </View>
      ) : null}

      {rx?.symptoms?.length ? (
        <View style={styles.section}>
          <Text style={styles.label}>Symptoms</Text>
          <Text style={styles.value}>{rx.symptoms.join(', ')}</Text>
        </View>
      ) : null}

      {rx?.allergies?.length ? (
        <View style={styles.section}>
          <Text style={styles.label}>Allergies</Text>
          <Text style={styles.value}>{rx.allergies.join(', ')}</Text>
        </View>
      ) : null}

      <View style={styles.section}>
        <Text style={styles.label}>
          Medications ({extractedData.medicines.length})
        </Text>
        {extractedData.medicines.length === 0 ? (
          <Text style={styles.mutedText}>No medications detected.</Text>
        ) : (
          extractedData.medicines.map((med, index) => {
            const name =
              med.normalizedName ??
              med.brandName ??
              med.originalName ??
              `Medication ${index + 1}`;
            const generic =
              med.genericName && med.genericName !== name
                ? `Generic: ${med.genericName}`
                : null;
            const details = joinNonEmpty(
              [
                med.strength,
                med.dosageForm,
                med.route,
                med.dosage,
                med.frequency,
                med.duration,
                med.quantity ? `Qty: ${med.quantity}` : null,
                med.timing,
                med.foodInstruction,
              ],
              ' • '
            );

            return (
              <View key={`${name}-${index}`} style={styles.itemBox}>
                <Text style={styles.itemTitle}>{name}</Text>
                {generic ? <Text style={styles.itemMeta}>{generic}</Text> : null}
                {details ? <Text style={styles.itemMeta}>{details}</Text> : null}
                {med.specialInstructions ? (
                  <Text style={styles.itemNote}>{med.specialInstructions}</Text>
                ) : null}
              </View>
            );
          })
        )}
      </View>

      {extractedData.vitals.length > 0 ? (
        <View style={styles.section}>
          <Text style={styles.label}>Vitals ({extractedData.vitals.length})</Text>
          {extractedData.vitals.map((vital, index) => {
            const reading =
              vital.systolicValue != null && vital.diastolicValue != null
                ? `${vital.systolicValue}/${vital.diastolicValue} ${vital.unit ?? 'mmHg'}`
                : `${vital.value ?? ''} ${vital.unit ?? ''}`.trim();
            return (
              <View key={`${vital.type ?? 'vital'}-${index}`} style={styles.itemBox}>
                <Text style={styles.itemTitle}>{vital.type ?? 'Vital'}</Text>
                {reading ? <Text style={styles.itemMeta}>{reading}</Text> : null}
              </View>
            );
          })}
        </View>
      ) : null}

      {rx?.investigations?.length ? (
        <View style={styles.section}>
          <Text style={styles.label}>
            Investigations ({rx.investigations.length})
          </Text>
          {rx.investigations.map((inv, index) => (
            <View key={`${inv.name ?? 'inv'}-${index}`} style={styles.itemBox}>
              <Text style={styles.itemTitle}>{inv.name ?? 'Investigation'}</Text>
              {inv.investigationType ? (
                <Text style={styles.itemMeta}>{inv.investigationType}</Text>
              ) : null}
              {inv.instructions ? (
                <Text style={styles.itemNote}>{inv.instructions}</Text>
              ) : null}
            </View>
          ))}
        </View>
      ) : null}

      {rx?.clinicalNotes ? (
        <View style={styles.section}>
          <Text style={styles.label}>Clinical Notes</Text>
          <Text style={styles.value}>{rx.clinicalNotes}</Text>
        </View>
      ) : null}

      {rx?.advice ? (
        <View style={styles.section}>
          <Text style={styles.label}>Advice</Text>
          <Text style={styles.value}>{rx.advice}</Text>
        </View>
      ) : null}

      {rx?.followUpDate ? (
        <View style={styles.section}>
          <Text style={styles.label}>Follow-up Date</Text>
          <Text style={styles.value}>{rx.followUpDate}</Text>
        </View>
      ) : null}

      <View style={styles.actions}>
        {!confirmed ? (
          <PrimaryButton
            title="Confirm & Save to Records"
            onPress={onConfirm}
            loading={isConfirming}
          />
        ) : null}
        <SecondaryButton
          title="Scan Another Prescription"
          onPress={onReset}
          disabled={isConfirming}
        />
      </View>
    </View>
  );
};

const styles = StyleSheet.create({
  card: {
    backgroundColor: colors.surface,
    borderRadius: borderRadius.md,
    borderWidth: 1,
    borderColor: colors.border,
    padding: spacing.lg,
    marginBottom: spacing.lg,
  },
  headerRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginBottom: spacing.md,
    gap: spacing.sm,
  },
  headerLeft: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: spacing.sm,
    flex: 1,
  },
  title: {
    ...typography.h3,
  },
  sectionTitle: {
    ...typography.h3,
    marginBottom: spacing.sm,
  },
  section: {
    marginTop: spacing.md,
  },
  label: {
    ...typography.label,
    marginBottom: spacing.xs,
  },
  value: {
    ...typography.bodyMedium,
  },
  mutedText: {
    ...typography.caption,
    marginTop: spacing.xs,
  },
  itemBox: {
    backgroundColor: colors.surfaceMuted,
    borderRadius: borderRadius.sm,
    padding: spacing.sm + 2,
    marginTop: spacing.xs,
  },
  itemTitle: {
    ...typography.bodyMedium,
    fontWeight: '600',
  },
  itemMeta: {
    ...typography.caption,
    marginTop: 2,
  },
  itemNote: {
    ...typography.caption,
    color: colors.teal,
    marginTop: 2,
  },
  actions: {
    marginTop: spacing.lg,
    gap: spacing.sm,
  },
  topGap: {
    marginTop: spacing.md,
  },
});
