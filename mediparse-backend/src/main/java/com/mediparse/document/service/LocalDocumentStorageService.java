package com.mediparse.document.service;

import com.mediparse.common.exception.BadRequestException;
import com.mediparse.common.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class LocalDocumentStorageService implements DocumentStorageService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "pdf");
    private static final Map<String, String> EXTENSION_TO_MIME = Map.of(
            "jpg", "image/jpeg",
            "jpeg", "image/jpeg",
            "png", "image/png",
            "pdf", "application/pdf"
    );

    private final Path rootLocation;
    private final long maxFileSizeBytes;

    public LocalDocumentStorageService(
            @Value("${mediparse.storage.base-dir:./storage/prescriptions}") String baseDir,
            @Value("${mediparse.storage.max-file-size-bytes:26214400}") long maxFileSizeBytes
    ) {
        this.rootLocation = Paths.get(baseDir).toAbsolutePath().normalize();
        this.maxFileSizeBytes = maxFileSizeBytes;
        try {
            Files.createDirectories(this.rootLocation);
        } catch (IOException e) {
            throw new IllegalStateException("Could not initialize document storage directory", e);
        }
    }

    @Override
    public StoredFile store(UUID ownerUserId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("EMPTY_FILE", "Uploaded file is empty");
        }
        if (file.getSize() > maxFileSizeBytes) {
            throw new BadRequestException("FILE_TOO_LARGE", "Uploaded file exceeds maximum allowed size");
        }

        String sanitizedOriginal = sanitizeDisplayFilename(file.getOriginalFilename());
        String extension = extractExtension(sanitizedOriginal);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new BadRequestException(
                    "UNSUPPORTED_FILE_TYPE",
                    "Only JPG, JPEG, PNG, and PDF files are supported"
            );
        }

        String resolvedMime = resolveAndValidateMimeType(file, extension);
        String storedFileName = UUID.randomUUID() + "." + extension;

        Path userDir = rootLocation.resolve(ownerUserId.toString()).normalize();
        if (!userDir.startsWith(rootLocation)) {
            throw new BadRequestException("INVALID_PATH", "Invalid storage path");
        }

        try {
            Files.createDirectories(userDir);
            Path destination = userDir.resolve(storedFileName).normalize();
            if (!destination.startsWith(userDir)) {
                throw new BadRequestException("INVALID_PATH", "Invalid destination path");
            }
            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, destination, StandardCopyOption.REPLACE_EXISTING);
            }
            return new StoredFile(
                    sanitizedOriginal,
                    storedFileName,
                    resolvedMime,
                    file.getSize(),
                    destination.toString()
            );
        } catch (IOException e) {
            throw new IllegalStateException("Failed to store uploaded document", e);
        }
    }

    @Override
    public Resource loadAsResource(String storagePath) {
        try {
            Path file = Paths.get(storagePath).toAbsolutePath().normalize();
            if (!file.startsWith(rootLocation) || !Files.exists(file)) {
                throw new ResourceNotFoundException("Document file not found");
            }
            Resource resource = new UrlResource(file.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new ResourceNotFoundException("Document file is not readable");
            }
            return resource;
        } catch (MalformedURLException e) {
            throw new ResourceNotFoundException("Document file not found");
        }
    }

    @Override
    public void delete(String storagePath) {
        try {
            Path file = Paths.get(storagePath).toAbsolutePath().normalize();
            if (file.startsWith(rootLocation)) {
                Files.deleteIfExists(file);
            }
        } catch (IOException ignored) {
            // Best-effort cleanup
        }
    }

    private String sanitizeDisplayFilename(String rawFilename) {
        if (rawFilename == null || rawFilename.isBlank()) {
            return "document";
        }
        String baseName = Paths.get(rawFilename).getFileName().toString();
        return baseName.replaceAll("[^a-zA-Z0-9._-]", "_");
    }

    private String extractExtension(String filename) {
        int idx = filename.lastIndexOf('.');
        if (idx < 0 || idx == filename.length() - 1) {
            return "";
        }
        return filename.substring(idx + 1).toLowerCase(Locale.ROOT);
    }

    private String resolveAndValidateMimeType(MultipartFile file, String extension) {
        String expectedMime = EXTENSION_TO_MIME.get(extension);
        String declaredMime = file.getContentType();
        if (declaredMime != null && !declaredMime.isBlank() && !declaredMime.equalsIgnoreCase("application/octet-stream")) {
            String normalized = declaredMime.toLowerCase(Locale.ROOT).split(";")[0].trim();
            if (!normalized.equals(expectedMime) && !(extension.equals("jpg") && normalized.equals("image/jpg"))) {
                throw new BadRequestException(
                        "MIME_TYPE_MISMATCH",
                        "File content type " + normalized + " does not match extension ." + extension
                );
            }
        }
        return expectedMime;
    }
}
