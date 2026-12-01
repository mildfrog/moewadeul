package com.moewadeul.content.review.infrastructure;

import java.time.Instant;
import java.time.LocalDate;

public record SpotReviewRow(
        long reviewId,
        long authorId,
        String authorNickname,
        LocalDate visitedDate,
        int rating,
        String content,
        Instant createdAt) {}
