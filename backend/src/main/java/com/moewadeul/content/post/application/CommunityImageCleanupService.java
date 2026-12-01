package com.moewadeul.content.post.application;

import com.moewadeul.common.storage.ImageStorage;
import com.moewadeul.content.image.application.ImageCleanupService;
import com.moewadeul.content.post.domain.CommunityImage;
import com.moewadeul.content.post.infrastructure.CommunityImageMapper;
import java.time.Clock;
import org.springframework.stereotype.Service;

@Service
class CommunityImageCleanupService extends ImageCleanupService {

    CommunityImageCleanupService(CommunityImageMapper communityImageMapper, ImageStorage imageStorage, Clock clock) {
        super(CommunityImage.KIND, communityImageMapper, imageStorage, clock);
    }
}
