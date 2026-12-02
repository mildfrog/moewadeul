package com.moewadeul.trust.companion.presentation;

import com.moewadeul.trust.companion.domain.CompanionReviewTag;
import com.moewadeul.trust.companion.domain.ReceivedCompanionReview;
import java.time.Instant;
import java.util.List;
import org.jspecify.annotations.Nullable;

sealed interface ReceivedCompanionReviewResponse {

    record Revealed(
            long reviewId,
            long basecampId,
            String basecampTitle,
            ReviewerResponse reviewer,
            boolean rejoinWanted,
            List<CompanionReviewTag> tags,
            @Nullable String comment,
            Instant createdAt,
            boolean revealed)
            implements ReceivedCompanionReviewResponse {}

    record Sealed(long basecampId, boolean revealed) implements ReceivedCompanionReviewResponse {}

    record ReviewerResponse(long memberId, String nickname) {}

    static ReceivedCompanionReviewResponse from(ReceivedCompanionReview review) {
        if (!review.revealed()) {
            return new Sealed(review.basecampId(), false);
        }
        return new Revealed(
                review.reviewId(),
                review.basecampId(),
                review.basecampTitle(),
                new ReviewerResponse(review.reviewerId(), review.reviewerNickname()),
                review.rejoinWanted(),
                review.tags(),
                review.comment(),
                review.createdAt(),
                true);
    }
}
