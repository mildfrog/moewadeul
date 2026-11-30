package com.moewadeul.content.review;

import com.moewadeul.common.storage.ImageStorage;
import com.moewadeul.content.image.AttachableImage.Thumbnail;
import com.moewadeul.content.image.ImageUploadService;
import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Service;

@Service
class ReviewImageUploadService extends ImageUploadService<ReviewImage> {

    ReviewImageUploadService(
            ReviewImageRepository reviewImageRepository,
            ReviewImageMapper reviewImageMapper,
            ImageStorage imageStorage,
            Clock clock) {
        super(ReviewImage.KIND, reviewImageRepository, reviewImageMapper, imageStorage, clock);
    }

    @Override
    protected ReviewImage newImage(
            long memberId, String objectKey, String contentType, long sizeBytes, Instant now, Thumbnail thumbnail) {
        return ReviewImage.issue(memberId, objectKey, contentType, sizeBytes, now, thumbnail);
    }
}
