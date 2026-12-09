package com.joyfe.flashbid.service;

import com.joyfe.flashbid.exception.InvalidOperationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FileStorageServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void storeImageSavesValidPngAndReturnsMetadata() {
        FileStorageService service = new FileStorageService(tempDir.toString());
        byte[] content = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47};
        MockMultipartFile file = new MockMultipartFile("file", "foto.png", "image/png", content);

        FileStorageService.StoredFile stored = service.storeImage(file);

        assertThat(stored.filename()).endsWith(".png");
        assertThat(stored.contentType()).isEqualTo("image/png");
        assertThat(stored.size()).isEqualTo(content.length);
        assertThat(Files.exists(tempDir.resolve(stored.filename()))).isTrue();
    }

    @Test
    void storeImageRejectsUnsupportedContentType() {
        FileStorageService service = new FileStorageService(tempDir.toString());
        MockMultipartFile file = new MockMultipartFile("file", "doc.pdf", "application/pdf", "pdf".getBytes());

        assertThatThrownBy(() -> service.storeImage(file))
                .isInstanceOf(InvalidOperationException.class)
                .hasMessageContaining("Formato de imagen no permitido");
    }

    @Test
    void storeImageRejectsEmptyFile() {
        FileStorageService service = new FileStorageService(tempDir.toString());
        MockMultipartFile file = new MockMultipartFile("file", "empty.png", "image/png", new byte[0]);

        assertThatThrownBy(() -> service.storeImage(file))
                .isInstanceOf(InvalidOperationException.class)
                .hasMessageContaining("Debes seleccionar una imagen");
    }
}
