package com.moewadeul.moderation.review.domain;

import com.moewadeul.common.module.ModuleApi;
import java.time.Instant;

@ModuleApi
public record RecentReport(String reason, String content, Instant createdAt) {

    public static final int MAX_PER_TARGET = 5;
}
