package com.moewadeul.content.review.application;

import com.moewadeul.common.image.application.ImageView;
import com.moewadeul.content.review.infrastructure.SpotReviewRow;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record SpotReviewItem(
        long reviewId,
        long authorId,
        String authorNickname,
        LocalDate visitedDate,
        int rating,
        String content,
        List<ImageView> images,
        Instant createdAt) {

    static SpotReviewItem from(SpotReviewRow row, List<ImageView> images) {
        return new SpotReviewItem(
                row.reviewId(),
                row.authorId(),
                row.authorNickname(),
                row.visitedDate(),
                row.rating(),
                row.content(),
                List.copyOf(images),
                row.createdAt());
    }
}
