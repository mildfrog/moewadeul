package com.moewadeul.content.review.application;

import com.moewadeul.common.storage.ImageStorage;
import com.moewadeul.content.image.application.ImageCleanupService;
import com.moewadeul.content.review.domain.ReviewImage;
import com.moewadeul.content.review.infrastructure.ReviewImageMapper;
import java.time.Clock;
import org.springframework.stereotype.Service;

@Service
class ReviewImageCleanupService extends ImageCleanupService {

    ReviewImageCleanupService(ReviewImageMapper reviewImageMapper, ImageStorage imageStorage, Clock clock) {
        super(ReviewImage.KIND, reviewImageMapper, imageStorage, clock);
    }
}
