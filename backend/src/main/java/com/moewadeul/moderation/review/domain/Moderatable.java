package com.moewadeul.moderation.review.domain;

import java.time.Instant;
import org.springframework.modulith.NamedInterface;

@NamedInterface(name = "api", propagate = false)
public interface Moderatable {

    ModerationStatus getStatus();

    void hide(Instant now);

    void restore(Instant now);
}
