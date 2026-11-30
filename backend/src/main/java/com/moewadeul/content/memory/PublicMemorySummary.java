package com.moewadeul.content.memory;

import java.time.Instant;
import java.time.LocalDate;

record PublicMemorySummary(
        long memoryId,
        Long spotId,
        String spotName,
        ApproximateLocation approximate,
        LocalDate visitedDate,
        int nights,
        String excerpt,
        String thumbnailUrl,
        long imageCount,
        long likeCount,
        Instant createdAt) {}
