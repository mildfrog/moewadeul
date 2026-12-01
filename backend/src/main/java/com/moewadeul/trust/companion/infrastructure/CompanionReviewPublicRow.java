package com.moewadeul.trust.companion.infrastructure;

import java.time.Instant;

public record CompanionReviewPublicRow(String tags, String comment, Instant createdAt) {}
