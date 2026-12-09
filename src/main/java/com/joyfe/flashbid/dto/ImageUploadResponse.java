package com.joyfe.flashbid.dto;

public record ImageUploadResponse(
        String url,
        String filename,
        String contentType,
        long size
) {
}
