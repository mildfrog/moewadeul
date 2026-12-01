package com.moewadeul.content.post.presentation;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.moewadeul.content.image.domain.ImageUpload;
import java.time.Instant;
import java.util.Map;

record CommunityImageUploadResponse(
        long imageId,
        String uploadUrl,
        String method,
        Map<String, String> headers,
        Instant expiresAt,
        @JsonInclude(JsonInclude.Include.NON_NULL) ThumbnailUpload thumbnailUpload) {

    private static final String UPLOAD_METHOD = "PUT";

    static CommunityImageUploadResponse from(ImageUpload upload) {
        return new CommunityImageUploadResponse(
                upload.imageId(),
                upload.uploadUrl(),
                UPLOAD_METHOD,
                upload.headers(),
                upload.expiresAt(),
                ThumbnailUpload.from(upload.thumbnailUpload()));
    }

    public record ThumbnailUpload(String uploadUrl, String method, Map<String, String> headers, Instant expiresAt) {

        static ThumbnailUpload from(ImageUpload.ThumbnailUpload upload) {
            if (upload == null) {
                return null;
            }
            return new ThumbnailUpload(upload.uploadUrl(), UPLOAD_METHOD, upload.headers(), upload.expiresAt());
        }
    }
}
