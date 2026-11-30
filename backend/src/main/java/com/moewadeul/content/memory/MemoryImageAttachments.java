package com.moewadeul.content.memory;

import com.moewadeul.common.storage.ImageStorage;
import com.moewadeul.content.image.ImageAttachments;
import java.time.Clock;
import org.springframework.stereotype.Component;

@Component
class MemoryImageAttachments extends ImageAttachments<MemoryImage> {

    MemoryImageAttachments(MemoryImageRepository memoryImageRepository, ImageStorage imageStorage, Clock clock) {
        super(MemoryImage.KIND, memoryImageRepository, imageStorage, clock);
    }
}
