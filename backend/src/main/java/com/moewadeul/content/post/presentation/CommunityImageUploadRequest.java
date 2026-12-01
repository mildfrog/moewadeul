package com.moewadeul.content.post.presentation;

import com.moewadeul.content.image.application.ImageUploadCommand;
import com.moewadeul.content.image.domain.AttachableImage;
import com.moewadeul.content.image.domain.ThumbnailedImage;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

record CommunityImageUploadRequest(
        @Schema(pattern = "image/(jpeg|png|webp)") @NotNull(message = "이미지 형식을 입력해 주세요.")
        String contentType,

        @Schema(minimum = "1", maximum = "" + AttachableImage.MAX_SIZE_BYTES) @NotNull(message = "이미지 크기를 입력해 주세요.")
        Long sizeBytes,

        @Schema(minimum = "1", maximum = "" + ThumbnailedImage.MAX_THUMBNAIL_SIZE_BYTES)
        Long thumbnailSizeBytes) {

    ImageUploadCommand toCommand() {
        return new ImageUploadCommand(contentType, sizeBytes, thumbnailSizeBytes);
    }
}
