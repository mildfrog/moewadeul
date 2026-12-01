package com.moewadeul.content.post;

import com.moewadeul.common.storage.ImageStorage;
import com.moewadeul.content.image.ImageCleanupService;
import java.time.Clock;
import org.springframework.stereotype.Service;

@Service
class CommunityImageCleanupService extends ImageCleanupService {

    CommunityImageCleanupService(CommunityImageMapper communityImageMapper, ImageStorage imageStorage, Clock clock) {
        super(CommunityImage.KIND, communityImageMapper, imageStorage, clock);
    }
}
