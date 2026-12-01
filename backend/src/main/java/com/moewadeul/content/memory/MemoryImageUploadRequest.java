package com.moewadeul.content.memory;

import com.moewadeul.content.image.AttachableImage;
import com.moewadeul.content.image.ImageUploadCommand;
import com.moewadeul.content.image.ThumbnailedImage;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

record MemoryImageUploadRequest(
        @Schema(pattern = "image/(jpeg|png|webp)") @NotNull(message = "사진 형식을 입력해 주세요.")
        String contentType,

        @Schema(minimum = "1", maximum = "" + AttachableImage.MAX_SIZE_BYTES) @NotNull(message = "사진 크기를 입력해 주세요.")
        Long sizeBytes,

        @Schema(minimum = "1", maximum = "" + ThumbnailedImage.MAX_THUMBNAIL_SIZE_BYTES)
        Long thumbnailSizeBytes) {

    ImageUploadCommand toCommand() {
        return new ImageUploadCommand(contentType, sizeBytes, thumbnailSizeBytes);
    }
}
