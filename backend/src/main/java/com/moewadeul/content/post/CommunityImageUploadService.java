package com.moewadeul.content.post;

import com.moewadeul.common.storage.ImageStorage;
import com.moewadeul.content.image.AttachableImage.Thumbnail;
import com.moewadeul.content.image.ImageUploadService;
import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Service;

@Service
class CommunityImageUploadService extends ImageUploadService<CommunityImage> {

    CommunityImageUploadService(
            CommunityImageRepository communityImageRepository,
            CommunityImageMapper communityImageMapper,
            ImageStorage imageStorage,
            Clock clock) {
        super(CommunityImage.KIND, communityImageRepository, communityImageMapper, imageStorage, clock);
    }

    @Override
    protected CommunityImage newImage(
            long memberId, String objectKey, String contentType, long sizeBytes, Instant now, Thumbnail thumbnail) {
        return CommunityImage.issue(memberId, objectKey, contentType, sizeBytes, now, thumbnail);
    }
}
