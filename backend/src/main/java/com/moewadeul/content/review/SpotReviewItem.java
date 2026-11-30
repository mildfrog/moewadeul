package com.moewadeul.content.review;

import com.moewadeul.common.image.application.ImageView;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

record SpotReviewItem(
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
