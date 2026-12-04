package com.moewadeul.content.memory.application;

import com.moewadeul.common.external.ExternalApiMetrics;
import com.moewadeul.common.storage.ImageStorage;
import com.moewadeul.content.image.application.ImageAttachmentService;
import com.moewadeul.content.memory.domain.MemoryImage;
import com.moewadeul.content.memory.domain.MemoryImageRepository;
import java.time.Clock;
import org.springframework.stereotype.Component;

@Component
class MemoryImageAttachments extends ImageAttachmentService<MemoryImage> {

    MemoryImageAttachments(
            MemoryImageRepository memoryImageRepository,
            ImageStorage imageStorage,
            ExternalApiMetrics metrics,
            Clock clock) {
        super(MemoryImage.KIND, memoryImageRepository, imageStorage, metrics, clock);
    }
}
