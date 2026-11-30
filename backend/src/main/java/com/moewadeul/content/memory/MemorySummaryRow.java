package com.moewadeul.content.memory;

import java.time.Instant;
import java.time.LocalDate;

record MemorySummaryRow(
        long memoryId,
        Long spotId,
        String spotName,
        double latitude,
        double longitude,
        LocalDate visitedDate,
        int nights,
        String excerpt,
        MemoryVisibility visibility,
        MemoryStatus status,
        String thumbnailKey,
        long imageCount,
        long likeCount,
        Instant createdAt) {}
