package com.moewadeul.trust.companion;

import java.time.Instant;
import java.util.List;
import org.jspecify.annotations.Nullable;

record PublicCompanionReviewResponse(
        List<CompanionReviewTag> tags, @Nullable String comment, Instant createdAt) {

    static PublicCompanionReviewResponse from(PublicCompanionReview review) {
        return new PublicCompanionReviewResponse(review.tags(), review.comment(), review.createdAt());
    }
}
