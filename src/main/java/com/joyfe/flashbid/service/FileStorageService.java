package com.joyfe.flashbid.service;

import com.joyfe.flashbid.exception.InvalidOperationException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.UUID;

@Service
public class FileStorageService {

    private static final long MAX_FILE_SIZE_BYTES = 5L * 1024 * 1024; // 5 MB

    private static final Map<String, String> ALLOWED_CONTENT_TYPES = Map.of(
            "image/jpeg", ".jpg",
            "image/png", ".png",
            "image/webp", ".webp",
            "image/gif", ".gif"
    );

    private final Path storageRoot;

    public FileStorageService(@Value("${flashbid.uploads.dir:uploads}") String uploadDir) {
        this.storageRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    public StoredFile storeImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidOperationException("Debes seleccionar una imagen para subir.");
        }

        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new InvalidOperationException("La imagen supera el tamaño máximo permitido de 5 MB.");
        }

        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_CONTENT_TYPES.containsKey(contentType.toLowerCase())) {
            throw new InvalidOperationException("Formato de imagen no permitido. Usa JPG, PNG, WEBP o GIF.");
        }

        String extension = ALLOWED_CONTENT_TYPES.get(contentType.toLowerCase());
        String filename = UUID.randomUUID() + extension;

        try {
            Files.createDirectories(storageRoot);
            Path targetPath = storageRoot.resolve(filename).normalize();
            if (!targetPath.startsWith(storageRoot)) {
                throw new InvalidOperationException("Ruta de almacenamiento no válida.");
            }
            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, targetPath, StandardCopyOption.REPLACE_EXISTING);
            }
            return new StoredFile(filename, contentType.toLowerCase(), file.getSize());
        } catch (IOException ex) {
            throw new IllegalStateException("No se pudo guardar la imagen en el servidor.", ex);
        }
    }

    public record StoredFile(String filename, String contentType, long size) {
    }
}
