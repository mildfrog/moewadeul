package com.moewadeul.moderation.review.domain;

import java.time.Instant;
import org.springframework.modulith.NamedInterface;

@NamedInterface(name = "api", propagate = false)
public record RecentReport(String reason, String content, Instant createdAt) {

    public static final int MAX_PER_TARGET = 5;
}
