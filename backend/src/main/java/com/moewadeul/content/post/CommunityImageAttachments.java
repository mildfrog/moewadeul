package com.moewadeul.content.post;

import com.moewadeul.common.storage.ImageStorage;
import com.moewadeul.content.image.ImageAttachments;
import java.time.Clock;
import org.springframework.stereotype.Component;

@Component
class CommunityImageAttachments extends ImageAttachments<CommunityImage> {

    CommunityImageAttachments(
            CommunityImageRepository communityImageRepository, ImageStorage imageStorage, Clock clock) {
        super(CommunityImage.KIND, communityImageRepository, imageStorage, clock);
    }
}
