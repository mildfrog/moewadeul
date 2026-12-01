package com.moewadeul.content.memory;

import com.moewadeul.common.storage.ImageStorage;
import com.moewadeul.content.image.AttachableImage.Thumbnail;
import com.moewadeul.content.image.ImageUploadService;
import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Service;

@Service
class MemoryImageUploadService extends ImageUploadService<MemoryImage> {

    MemoryImageUploadService(
            MemoryImageRepository memoryImageRepository,
            MemoryImageMapper memoryImageMapper,
            ImageStorage imageStorage,
            Clock clock) {
        super(MemoryImage.KIND, memoryImageRepository, memoryImageMapper, imageStorage, clock);
    }

    @Override
    protected MemoryImage newImage(
            long memberId, String objectKey, String contentType, long sizeBytes, Instant now, Thumbnail thumbnail) {
        return MemoryImage.issue(memberId, objectKey, contentType, sizeBytes, now, thumbnail);
    }
}
