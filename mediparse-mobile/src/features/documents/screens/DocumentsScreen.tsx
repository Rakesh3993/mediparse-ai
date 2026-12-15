import React, { useEffect, useRef, useState } from 'react';
import {
  Alert,
  Image,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  View,
} from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';
import * as DocumentPicker from 'expo-document-picker';
import * as ImagePicker from 'expo-image-picker';
import { Ionicons } from '@expo/vector-icons';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { normalizeApiError } from '../../../api/client';
import type {
  ConfirmExtractionRequest,
  DocumentResponse,
  DocumentType,
  ExtractionJobStatus,
  ExtractionReviewResponse,
  VitalType,
} from '../../../api/apiTypes';
import {
  AppHeader,
  LoadingIndicator,
  PrimaryButton,
  SecondaryButton,
  SectionHeader,
  StatusBadge,
} from '../../../components';
import { APP_CONFIG } from '../../../config/constants';
import { borderRadius, colors, spacing, typography } from '../../../config/theme';
import { useAuthStore } from '../../../store/authStore';
import { documentsApi } from '../api/documentsApi';
import { ExtractionResultsCard } from '../components/ExtractionResultsCard';

interface SelectedFile {
  uri: string;
  name: string;
  mimeType: string;
  size?: number;
  isImage: boolean;
}

const DOCUMENT_TYPES: Array<{ value: DocumentType; label: string }> = [
  { value: 'PRESCRIPTION', label: 'Prescription' },
  { value: 'LAB_REPORT', label: 'Lab Report' },
  { value: 'DISCHARGE_SUMMARY', label: 'Discharge' },
  { value: 'MEDICAL_CERTIFICATE', label: 'Certificate' },
  { value: 'OTHER', label: 'Other' },
];

const VALID_VITAL_TYPES = new Set<VitalType>([
  'BLOOD_PRESSURE',
  'HEART_RATE',
  'SPO2',
  'TEMPERATURE',
  'WEIGHT',
  'HEIGHT',
  'BMI',
  'FASTING_BLOOD_SUGAR',
  'RANDOM_BLOOD_SUGAR',
  'POSTPRANDIAL_BLOOD_SUGAR',
  'RESPIRATORY_RATE',
]);

function inferMimeType(fileName: string, fallback = 'image/jpeg'): string {
  const lower = fileName.toLowerCase();
  if (lower.endsWith('.pdf')) return 'application/pdf';
  if (lower.endsWith('.png')) return 'image/png';
  if (lower.endsWith('.jpg') || lower.endsWith('.jpeg')) return 'image/jpeg';
  return fallback;
}

function getStatusBadgeVariant(
  status: DocumentResponse['processingStatus']
): 'success' | 'warning' | 'error' | 'info' {
  switch (status) {
    case 'CONFIRMED':
    case 'EXTRACTED':
      return 'success';
    case 'PARTIALLY_COMPLETED':
    case 'QUEUED':
    case 'PROCESSING':
      return 'warning';
    case 'FAILED':
      return 'error';
    default:
      return 'info';
  }
}

export const DocumentsScreen: React.FC = () => {
  const queryClient = useQueryClient();
  const currentUser = useAuthStore((state) => state.user);
  const isMountedRef = useRef(true);

  const [documentType, setDocumentType] = useState<DocumentType>('PRESCRIPTION');
  const [selectedFile, setSelectedFile] = useState<SelectedFile | null>(null);
  const [scanPhase, setScanPhase] = useState<
    'idle' | 'uploading' | 'extracting' | 'ready'
  >('idle');
  const [jobStatus, setJobStatus] = useState<ExtractionJobStatus | null>(null);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [review, setReview] = useState<ExtractionReviewResponse | null>(null);
  const [isConfirming, setIsConfirming] = useState(false);

  useEffect(() => {
    isMountedRef.current = true;
    return () => {
      isMountedRef.current = false;
    };
  }, []);

  const documentsQuery = useQuery({
    queryKey: ['documents', 'list'],
    queryFn: () => documentsApi.listDocuments({ page: 0, size: 10 }),
  });

  const handleSelectAsset = (asset: {
    uri: string;
    fileName?: string | null;
    mimeType?: string | null;
    fileSize?: number;
  }) => {
    const name = asset.fileName ?? `prescription_${Date.now()}.jpg`;
    const mimeType = asset.mimeType ?? inferMimeType(name);
    if (asset.fileSize && asset.fileSize > APP_CONFIG.maxFileSizeBytes) {
      setErrorMessage('File exceeds the 25 MB upload limit.');
      return;
    }

    setErrorMessage(null);
    setReview(null);
    setScanPhase('idle');
    setSelectedFile({
      uri: asset.uri,
      name,
      mimeType,
      size: asset.fileSize,
      isImage: mimeType.startsWith('image/'),
    });
  };

  const handleTakePhoto = async () => {
    setErrorMessage(null);
    const permission = await ImagePicker.requestCameraPermissionsAsync();
    if (!permission.granted) {
      Alert.alert(
        'Camera Permission Required',
        'Please enable camera access in your device settings to scan prescriptions.'
      );
      return;
    }

    const result = await ImagePicker.launchCameraAsync({
      mediaTypes: ['images'],
      quality: 0.9,
      allowsEditing: true,
    });

    if (!result.canceled && result.assets[0]) {
      handleSelectAsset(result.assets[0]);
    }
  };

  const handlePickFromGallery = async () => {
    setErrorMessage(null);
    const permission = await ImagePicker.requestMediaLibraryPermissionsAsync();
    if (!permission.granted) {
      Alert.alert(
        'Photos Permission Required',
        'Please enable photo library access to choose a prescription image.'
      );
      return;
    }

    const result = await ImagePicker.launchImageLibraryAsync({
      mediaTypes: ['images'],
      quality: 0.9,
      allowsEditing: true,
    });

    if (!result.canceled && result.assets[0]) {
      handleSelectAsset(result.assets[0]);
    }
  };

  const handlePickDocument = async () => {
    setErrorMessage(null);
    const result = await DocumentPicker.getDocumentAsync({
      type: ['application/pdf', 'image/jpeg', 'image/png'],
      copyToCacheDirectory: true,
    });

    if (!result.canceled && result.assets[0]) {
      const doc = result.assets[0];
      const mimeType = doc.mimeType ?? inferMimeType(doc.name, 'application/pdf');
      if (doc.size && doc.size > APP_CONFIG.maxFileSizeBytes) {
        setErrorMessage('File exceeds the 25 MB upload limit.');
        return;
      }

      setReview(null);
      setScanPhase('idle');
      setSelectedFile({
        uri: doc.uri,
        name: doc.name,
        mimeType,
        size: doc.size,
        isImage: mimeType.startsWith('image/'),
      });
    }
  };

  const pollExtractionResult = async (documentId: string, jobId: string) => {
    let networkRetries = 0;

    while (isMountedRef.current) {
      try {
        const job = await documentsApi.getExtractionJob(jobId);
        if (!isMountedRef.current) return;

        setJobStatus(job.status);
        networkRetries = 0;

        if (job.status === 'COMPLETED' || job.status === 'PARTIALLY_COMPLETED') {
          const extraction = await documentsApi.getDocumentExtraction(documentId);
          if (!isMountedRef.current) return;
          setReview(extraction);
          setScanPhase('ready');
          void queryClient.invalidateQueries({ queryKey: ['documents', 'list'] });
          return;
        }

        if (job.status === 'FAILED') {
          setErrorMessage(job.errorMessage ?? 'Prescription extraction failed.');
          setScanPhase('idle');
          void queryClient.invalidateQueries({ queryKey: ['documents', 'list'] });
          return;
        }
      } catch (err) {
        const normalized = normalizeApiError(err);
        if (normalized.isNetworkError && networkRetries < APP_CONFIG.maxPollNetworkRetries) {
          networkRetries += 1;
        } else {
          if (!isMountedRef.current) return;
          setErrorMessage(normalized.message);
          setScanPhase('idle');
          return;
        }
      }

      await new Promise((resolve) =>
        setTimeout(resolve, APP_CONFIG.extractionPollIntervalMs)
      );
    }
  };

  const handleUploadAndScan = async () => {
    if (!selectedFile) return;

    setErrorMessage(null);
    setScanPhase('uploading');
    setJobStatus(null);

    try {
      const uploadRes = await documentsApi.uploadDocument({
        uri: selectedFile.uri,
        name: selectedFile.name,
        mimeType: selectedFile.mimeType,
        documentType,
      });
      if (!isMountedRef.current) return;

      setScanPhase('extracting');
      setJobStatus(uploadRes.jobStatus);
      await pollExtractionResult(uploadRes.documentId, uploadRes.extractionJobId);
    } catch (err) {
      if (!isMountedRef.current) return;
      setErrorMessage(normalizeApiError(err).message);
      setScanPhase('idle');
    }
  };

  const handleOpenExistingDocument = async (doc: DocumentResponse) => {
    if (
      doc.processingStatus !== 'EXTRACTED' &&
      doc.processingStatus !== 'PARTIALLY_COMPLETED' &&
      doc.processingStatus !== 'CONFIRMED'
    ) {
      setErrorMessage(`Document "${doc.originalFileName}" is currently ${doc.processingStatus}.`);
      return;
    }

    setErrorMessage(null);
    setScanPhase('extracting');
    try {
      const extraction = await documentsApi.getDocumentExtraction(doc.id);
      if (!isMountedRef.current) return;
      setReview(extraction);
      setScanPhase('ready');
    } catch (err) {
      if (!isMountedRef.current) return;
      setErrorMessage(normalizeApiError(err).message);
      setScanPhase('idle');
    }
  };

  const handleConfirmExtraction = async () => {
    if (!review || !review.extractedData) return;

    const { extractedData, patientMatch, documentId } = review;
    const selectedPatientId = patientMatch.suggestedPatientId ?? undefined;
    const fallbackPatientName =
      extractedData.patient?.name ??
      patientMatch.extractedPatientName ??
      currentUser?.fullName ??
      'Self';

    const payload: ConfirmExtractionRequest = {
      selectedPatientId: selectedPatientId ?? null,
      newPatient: selectedPatientId
        ? null
        : {
            fullName: fallbackPatientName,
            age: extractedData.patient?.age ?? null,
            dateOfBirth: extractedData.patient?.dateOfBirth ?? null,
            gender: extractedData.patient?.gender ?? null,
            phoneNumber: extractedData.patient?.phoneNumber ?? null,
            address: extractedData.patient?.address ?? null,
            patientIdentifier: extractedData.patient?.patientIdentifier ?? null,
          },
      confirmProfileSwitch: false,
      doctor: extractedData.doctor
        ? {
            name: extractedData.doctor.name,
            qualifications: extractedData.doctor.qualifications,
            specialization: extractedData.doctor.specialization,
            registrationNumber: extractedData.doctor.registrationNumber,
          }
        : null,
      hospital: extractedData.hospital
        ? {
            name: extractedData.hospital.name,
            address: extractedData.hospital.address,
            city: extractedData.hospital.city,
            state: extractedData.hospital.state,
            country: extractedData.hospital.country,
            pinCode: extractedData.hospital.pinCode,
            phoneNumber: extractedData.hospital.phoneNumber,
            email: extractedData.hospital.email,
            website: extractedData.hospital.website,
          }
        : null,
      prescription: extractedData.prescription
        ? {
            prescriptionDate: extractedData.prescription.prescriptionDate,
            diagnosisSummary: extractedData.prescription.diagnosis.join(', ') || null,
            chiefComplaints: extractedData.prescription.chiefComplaints.join(', ') || null,
            clinicalNotes: extractedData.prescription.clinicalNotes,
            advice: extractedData.prescription.advice,
            followUpDate: extractedData.prescription.followUpDate,
          }
        : null,
      medicines: extractedData.medicines.map((m) => ({
        originalExtractedName: m.originalName,
        normalizedName:
          m.normalizedName ?? m.brandName ?? m.originalName ?? 'Unknown Medicine',
        brandName: m.brandName,
        genericName: m.genericName,
        strength: m.strength,
        dosageForm: m.dosageForm,
        route: m.route,
        dosage: m.dosage,
        frequency: m.frequency,
        duration: m.duration,
        quantity: m.quantity,
        timing: m.timing,
        foodInstruction: m.foodInstruction,
        specialInstructions: m.specialInstructions,
      })),
      vitals: extractedData.vitals
        .filter((v): v is typeof v & { type: VitalType } =>
          Boolean(v.type && VALID_VITAL_TYPES.has(v.type as VitalType))
        )
        .map((v) => ({
          vitalType: v.type,
          value: v.value,
          unit: v.unit,
          systolicValue: v.systolicValue,
          diastolicValue: v.diastolicValue,
          measurementDate: v.measurementDate,
        })),
      diagnoses: (extractedData.prescription?.diagnosis ?? []).map((name) => ({
        name,
      })),
      investigations: (extractedData.prescription?.investigations ?? [])
        .filter((inv) => Boolean(inv.name))
        .map((inv) => ({
          name: inv.name as string,
          investigationType: inv.investigationType,
          instructions: inv.instructions,
        })),
      confirmationStatus: 'CONFIRMED',
    };

    setIsConfirming(true);
    setErrorMessage(null);
    try {
      await documentsApi.confirmExtraction(documentId, payload);
      const refreshed = await documentsApi.getDocumentExtraction(documentId);
      if (!isMountedRef.current) return;
      setReview(refreshed);
      void queryClient.invalidateQueries({ queryKey: ['documents', 'list'] });
      Alert.alert('Saved', 'Prescription data has been confirmed and saved to records.');
    } catch (err) {
      if (!isMountedRef.current) return;
      setErrorMessage(normalizeApiError(err).message);
    } finally {
      if (isMountedRef.current) {
        setIsConfirming(false);
      }
    }
  };

  const handleReset = () => {
    setSelectedFile(null);
    setReview(null);
    setErrorMessage(null);
    setScanPhase('idle');
    setJobStatus(null);
  };

  const isBusy = scanPhase === 'uploading' || scanPhase === 'extracting';

  return (
    <SafeAreaView style={styles.container} edges={['top']}>
      <AppHeader title="Scan Prescription" subtitle="Camera, gallery, or PDF upload" />
      <ScrollView contentContainerStyle={styles.scrollContent}>
        {errorMessage ? (
          <View style={styles.errorBanner}>
            <Text style={styles.errorText}>{errorMessage}</Text>
          </View>
        ) : null}

        {isBusy ? (
          <View style={styles.progressCard}>
            <LoadingIndicator
              message={
                scanPhase === 'uploading'
                  ? 'Uploading prescription...'
                  : `Extracting prescription data (${jobStatus ?? 'PROCESSING'})...`
              }
            />
          </View>
        ) : review && scanPhase === 'ready' ? (
          <ExtractionResultsCard
            review={review}
            onConfirm={() => void handleConfirmExtraction()}
            isConfirming={isConfirming}
            onReset={handleReset}
          />
        ) : (
          <View style={styles.scannerCard}>
            <Text style={styles.label}>Document Type</Text>
            <ScrollView
              horizontal
              showsHorizontalScrollIndicator={false}
              contentContainerStyle={styles.typeRow}
            >
              {DOCUMENT_TYPES.map((item) => {
                const active = documentType === item.value;
                return (
                  <Pressable
                    key={item.value}
                    onPress={() => setDocumentType(item.value)}
                    style={[styles.typeChip, active && styles.typeChipActive]}
                  >
                    <Text
                      style={[styles.typeChipText, active && styles.typeChipTextActive]}
                    >
                      {item.label}
                    </Text>
                  </Pressable>
                );
              })}
            </ScrollView>

            <View style={styles.actionGrid}>
              <PrimaryButton
                title="Take Photo (Camera)"
                onPress={() => void handleTakePhoto()}
              />
              <SecondaryButton
                title="Choose from Gallery"
                onPress={() => void handlePickFromGallery()}
              />
              <SecondaryButton
                title="Upload PDF or Image File"
                onPress={() => void handlePickDocument()}
              />
            </View>

            {selectedFile ? (
              <View style={styles.previewBox}>
                {selectedFile.isImage ? (
                  <Image
                    source={{ uri: selectedFile.uri }}
                    style={styles.previewImage}
                    resizeMode="cover"
                  />
                ) : (
                  <View style={styles.pdfPreview}>
                    <Ionicons
                      name="document-attach-outline"
                      size={32}
                      color={colors.primary}
                    />
                  </View>
                )}
                <View style={styles.previewMeta}>
                  <Text style={styles.previewName} numberOfLines={1}>
                    {selectedFile.name}
                  </Text>
                  <Text style={styles.previewSub}>
                    {selectedFile.size
                      ? `${(selectedFile.size / 1024).toFixed(0)} KB`
                      : selectedFile.mimeType}
                  </Text>
                </View>
                <PrimaryButton
                  title="Scan & Extract"
                  onPress={() => void handleUploadAndScan()}
                />
              </View>
            ) : null}
          </View>
        )}

        <SectionHeader title="Recent Scans" />
        {documentsQuery.isLoading ? (
          <LoadingIndicator message="Loading recent scans..." />
        ) : documentsQuery.data?.items.length ? (
          documentsQuery.data.items.map((doc) => (
            <Pressable
              key={doc.id}
              onPress={() => void handleOpenExistingDocument(doc)}
              style={styles.docRow}
            >
              <View style={styles.docInfo}>
                <Text style={styles.docName} numberOfLines={1}>
                  {doc.originalFileName}
                </Text>
                <Text style={styles.docMeta}>
                  {doc.documentType} • {new Date(doc.uploadedAt).toLocaleDateString()}
                </Text>
              </View>
              <StatusBadge
                label={doc.processingStatus}
                variant={getStatusBadgeVariant(doc.processingStatus)}
              />
            </Pressable>
          ))
        ) : (
          <Text style={styles.emptyText}>
            No scanned documents yet. Capture or upload a prescription above.
          </Text>
        )}
      </ScrollView>
    </SafeAreaView>
  );
};

const styles = StyleSheet.create({
  container: {
    flex: 1,
    backgroundColor: colors.background,
  },
  scrollContent: {
    padding: spacing.lg,
    paddingBottom: spacing.xxl,
  },
  errorBanner: {
    backgroundColor: colors.errorSoft,
    borderRadius: borderRadius.md,
    padding: spacing.md,
    marginBottom: spacing.md,
  },
  errorText: {
    ...typography.caption,
    color: colors.error,
  },
  progressCard: {
    backgroundColor: colors.surface,
    borderRadius: borderRadius.md,
    borderWidth: 1,
    borderColor: colors.border,
    padding: spacing.xl,
    marginBottom: spacing.lg,
  },
  scannerCard: {
    backgroundColor: colors.surface,
    borderRadius: borderRadius.md,
    borderWidth: 1,
    borderColor: colors.border,
    padding: spacing.lg,
    marginBottom: spacing.lg,
  },
  label: {
    ...typography.label,
    marginBottom: spacing.xs,
  },
  typeRow: {
    gap: spacing.sm,
    paddingBottom: spacing.md,
  },
  typeChip: {
    paddingHorizontal: spacing.md,
    paddingVertical: spacing.xs + 2,
    borderRadius: borderRadius.full,
    backgroundColor: colors.surfaceMuted,
    borderWidth: 1,
    borderColor: colors.border,
  },
  typeChipActive: {
    backgroundColor: colors.primarySoft,
    borderColor: colors.primary,
  },
  typeChipText: {
    ...typography.caption,
    color: colors.textSecondary,
    fontWeight: '600',
  },
  typeChipTextActive: {
    color: colors.primary,
  },
  actionGrid: {
    gap: spacing.sm,
  },
  previewBox: {
    marginTop: spacing.lg,
    paddingTop: spacing.md,
    borderTopWidth: 1,
    borderTopColor: colors.border,
    gap: spacing.sm,
  },
  previewImage: {
    width: '100%',
    height: 180,
    borderRadius: borderRadius.md,
    backgroundColor: colors.surfaceMuted,
  },
  pdfPreview: {
    height: 80,
    borderRadius: borderRadius.md,
    backgroundColor: colors.primarySoft,
    alignItems: 'center',
    justifyContent: 'center',
  },
  previewMeta: {
    gap: 2,
  },
  previewName: {
    ...typography.bodyMedium,
  },
  previewSub: {
    ...typography.caption,
  },
  docRow: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    backgroundColor: colors.surface,
    borderRadius: borderRadius.md,
    borderWidth: 1,
    borderColor: colors.border,
    padding: spacing.md,
    marginBottom: spacing.sm,
    gap: spacing.sm,
  },
  docInfo: {
    flex: 1,
  },
  docName: {
    ...typography.bodyMedium,
  },
  docMeta: {
    ...typography.caption,
    marginTop: 2,
  },
  emptyText: {
    ...typography.caption,
    color: colors.textMuted,
  },
});
