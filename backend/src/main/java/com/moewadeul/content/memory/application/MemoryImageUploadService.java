package com.moewadeul.content.memory.application;

import com.moewadeul.common.external.ExternalApiMetrics;
import com.moewadeul.common.storage.ImageStorage;
import com.moewadeul.content.image.application.ImageUploadService;
import com.moewadeul.content.image.domain.AttachableImage.Thumbnail;
import com.moewadeul.content.memory.domain.MemoryImage;
import com.moewadeul.content.memory.domain.MemoryImageRepository;
import com.moewadeul.content.memory.infrastructure.MemoryImageMapper;
import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Service;

@Service
public class MemoryImageUploadService extends ImageUploadService<MemoryImage> {

    MemoryImageUploadService(
            MemoryImageRepository memoryImageRepository,
            MemoryImageMapper memoryImageMapper,
            ImageStorage imageStorage,
            ExternalApiMetrics metrics,
            Clock clock) {
        super(MemoryImage.KIND, memoryImageRepository, memoryImageMapper, imageStorage, metrics, clock);
    }

    @Override
    protected MemoryImage newImage(
            long memberId, String objectKey, String contentType, long sizeBytes, Instant now, Thumbnail thumbnail) {
        return MemoryImage.issue(memberId, objectKey, contentType, sizeBytes, now, thumbnail);
    }
}
