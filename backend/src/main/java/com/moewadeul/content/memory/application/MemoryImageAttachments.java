package com.moewadeul.content.memory.application;

import com.moewadeul.content.image.application.ImageAttachmentService;
import com.moewadeul.content.memory.domain.MemoryImage;
import com.moewadeul.content.memory.domain.MemoryImageRepository;
import java.time.Clock;
import org.springframework.stereotype.Component;

@Component
class MemoryImageAttachments extends ImageAttachmentService<MemoryImage> {

    MemoryImageAttachments(MemoryImageRepository memoryImageRepository, Clock clock) {
        super(MemoryImage.KIND, memoryImageRepository, clock);
    }
}
