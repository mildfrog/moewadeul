package com.moewadeul.content.post.application;

import com.moewadeul.content.image.application.ImageAttachmentService;
import com.moewadeul.content.post.domain.CommunityImage;
import com.moewadeul.content.post.domain.CommunityImageRepository;
import java.time.Clock;
import org.springframework.stereotype.Component;

@Component
class CommunityImageAttachments extends ImageAttachmentService<CommunityImage> {

    CommunityImageAttachments(CommunityImageRepository communityImageRepository, Clock clock) {
        super(CommunityImage.KIND, communityImageRepository, clock);
    }
}
