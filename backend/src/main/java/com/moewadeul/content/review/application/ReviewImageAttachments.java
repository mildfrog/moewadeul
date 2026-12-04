package com.moewadeul.content.review.application;

import com.moewadeul.common.external.ExternalApiMetrics;
import com.moewadeul.common.storage.ImageStorage;
import com.moewadeul.content.image.application.ImageAttachmentService;
import com.moewadeul.content.review.domain.ReviewImage;
import com.moewadeul.content.review.domain.ReviewImageRepository;
import java.time.Clock;
import org.springframework.stereotype.Component;

@Component
class ReviewImageAttachments extends ImageAttachmentService<ReviewImage> {

    ReviewImageAttachments(
            ReviewImageRepository reviewImageRepository,
            ImageStorage imageStorage,
            ExternalApiMetrics metrics,
            Clock clock) {
        super(ReviewImage.KIND, reviewImageRepository, imageStorage, metrics, clock);
    }
}
