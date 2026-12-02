package com.moewadeul.moderation.review.domain;

import com.moewadeul.common.module.ModuleApi;
import java.time.Instant;

@ModuleApi
public interface Moderatable {

    ModerationStatus getStatus();

    void hide(Instant now);

    void restore(Instant now);
}
