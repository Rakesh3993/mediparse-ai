package com.mediparse.document.service;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

public interface DocumentStorageService {

    StoredFile store(UUID ownerUserId, MultipartFile file);

    Resource loadAsResource(String storagePath);

    void delete(String storagePath);

    record StoredFile(
            String originalFileName,
            String storedFileName,
            String contentType,
            long size,
            String storagePath
    ) {
    }
}
