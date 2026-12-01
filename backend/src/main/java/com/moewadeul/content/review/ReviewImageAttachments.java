package com.moewadeul.content.review;

import com.moewadeul.common.storage.ImageStorage;
import com.moewadeul.content.image.ImageAttachments;
import java.time.Clock;
import org.springframework.stereotype.Component;

@Component
class ReviewImageAttachments extends ImageAttachments<ReviewImage> {

    ReviewImageAttachments(ReviewImageRepository reviewImageRepository, ImageStorage imageStorage, Clock clock) {
        super(ReviewImage.KIND, reviewImageRepository, imageStorage, clock);
    }
}
