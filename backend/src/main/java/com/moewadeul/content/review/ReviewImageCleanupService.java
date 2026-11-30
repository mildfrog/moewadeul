package com.moewadeul.content.review;

import com.moewadeul.common.storage.ImageStorage;
import com.moewadeul.content.image.ImageCleanupService;
import java.time.Clock;
import org.springframework.stereotype.Service;

@Service
class ReviewImageCleanupService extends ImageCleanupService {

    ReviewImageCleanupService(ReviewImageMapper reviewImageMapper, ImageStorage imageStorage, Clock clock) {
        super(ReviewImage.KIND, reviewImageMapper, imageStorage, clock);
    }
}
