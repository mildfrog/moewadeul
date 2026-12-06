package com.moewadeul.content.review.application;

import com.moewadeul.common.external.ExternalApiMetrics;
import com.moewadeul.common.storage.ImageStorage;
import com.moewadeul.content.image.application.ImageUploadService;
import com.moewadeul.content.image.domain.AttachableImage.Thumbnail;
import com.moewadeul.content.review.domain.ReviewImage;
import com.moewadeul.content.review.domain.ReviewImageRepository;
import com.moewadeul.content.review.infrastructure.ReviewImageMapper;
import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Service;

@Service
public class ReviewImageUploadService extends ImageUploadService<ReviewImage> {

    ReviewImageUploadService(
            ReviewImageRepository reviewImageRepository,
            ReviewImageMapper reviewImageMapper,
            ImageStorage imageStorage,
            ExternalApiMetrics metrics,
            Clock clock) {
        super(ReviewImage.KIND, reviewImageRepository, reviewImageMapper, imageStorage, metrics, clock);
    }

    @Override
    protected ReviewImage newImage(
            long memberId, String objectKey, String contentType, long sizeBytes, Instant now, Thumbnail thumbnail) {
        return ReviewImage.issue(memberId, objectKey, contentType, sizeBytes, now, thumbnail);
    }
}
