package com.moewadeul.trust.companion.presentation;

import com.moewadeul.trust.companion.domain.CompanionReviewTag;
import com.moewadeul.trust.companion.domain.PublicCompanionReview;
import java.time.Instant;
import java.util.List;
import org.jspecify.annotations.Nullable;

record PublicCompanionReviewResponse(
        List<CompanionReviewTag> tags, @Nullable String comment, Instant createdAt) {

    static PublicCompanionReviewResponse from(PublicCompanionReview review) {
        return new PublicCompanionReviewResponse(review.tags(), review.comment(), review.createdAt());
    }
}
