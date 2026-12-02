package com.moewadeul.trust.companion.domain;

import java.time.Instant;
import java.util.List;

public record PublicCompanionReview(List<CompanionReviewTag> tags, String comment, Instant createdAt) {}
