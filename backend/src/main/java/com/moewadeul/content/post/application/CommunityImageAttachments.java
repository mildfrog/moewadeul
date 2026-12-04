package com.moewadeul.content.post.application;

import com.moewadeul.common.storage.ImageStorage;
import com.moewadeul.content.image.application.ImageAttachmentService;
import com.moewadeul.content.post.domain.CommunityImage;
import com.moewadeul.content.post.domain.CommunityImageRepository;
import java.time.Clock;
import org.springframework.stereotype.Component;

@Component
class CommunityImageAttachments extends ImageAttachmentService<CommunityImage> {

    CommunityImageAttachments(
            CommunityImageRepository communityImageRepository, ImageStorage imageStorage, Clock clock) {
        super(CommunityImage.KIND, communityImageRepository, imageStorage, clock);
    }
}
