package com.moewadeul.content.post.application;

import com.moewadeul.common.external.ExternalApiMetrics;
import com.moewadeul.common.storage.ImageStorage;
import com.moewadeul.content.image.application.ImageUploadService;
import com.moewadeul.content.image.domain.AttachableImage.Thumbnail;
import com.moewadeul.content.post.domain.CommunityImage;
import com.moewadeul.content.post.domain.CommunityImageRepository;
import com.moewadeul.content.post.infrastructure.CommunityImageMapper;
import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Service;

@Service
public class CommunityImageUploadService extends ImageUploadService<CommunityImage> {

    CommunityImageUploadService(
            CommunityImageRepository communityImageRepository,
            CommunityImageMapper communityImageMapper,
            ImageStorage imageStorage,
            ExternalApiMetrics metrics,
            Clock clock) {
        super(CommunityImage.KIND, communityImageRepository, communityImageMapper, imageStorage, metrics, clock);
    }

    @Override
    protected CommunityImage newImage(
            long memberId, String objectKey, String contentType, long sizeBytes, Instant now, Thumbnail thumbnail) {
        return CommunityImage.issue(memberId, objectKey, contentType, sizeBytes, now, thumbnail);
    }
}
