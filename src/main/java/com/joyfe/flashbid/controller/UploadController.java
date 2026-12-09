package com.joyfe.flashbid.controller;

import com.joyfe.flashbid.dto.ImageUploadResponse;
import com.joyfe.flashbid.service.FileStorageService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/api/v1/uploads")
public class UploadController {

    private final FileStorageService fileStorageService;

    public UploadController(FileStorageService fileStorageService) {
        this.fileStorageService = fileStorageService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ImageUploadResponse> uploadImage(@RequestParam("file") MultipartFile file) {
        FileStorageService.StoredFile stored = fileStorageService.storeImage(file);
        String publicUrl = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/uploads/")
                .path(stored.filename())
                .toUriString();

        ImageUploadResponse response = new ImageUploadResponse(
                publicUrl,
                stored.filename(),
                stored.contentType(),
                stored.size()
        );
        return ResponseEntity.created(URI.create(publicUrl)).body(response);
    }
}
