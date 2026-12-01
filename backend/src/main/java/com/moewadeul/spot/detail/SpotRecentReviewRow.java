package com.moewadeul.spot.detail;

import java.time.Instant;
import java.time.LocalDate;

record SpotRecentReviewRow(
        long reviewId,
        long authorId,
        String authorNickname,
        LocalDate visitedDate,
        int rating,
        String content,
        Instant createdAt) {}
