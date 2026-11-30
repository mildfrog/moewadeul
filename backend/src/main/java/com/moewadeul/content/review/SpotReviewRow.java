package com.moewadeul.content.review;

import java.time.Instant;
import java.time.LocalDate;

record SpotReviewRow(
        long reviewId,
        long authorId,
        String authorNickname,
        LocalDate visitedDate,
        int rating,
        String content,
        Instant createdAt) {}
