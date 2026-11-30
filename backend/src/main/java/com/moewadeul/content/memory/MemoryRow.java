package com.moewadeul.content.memory;

import java.time.Instant;
import java.time.LocalDate;

record MemoryRow(
        long memoryId,
        long authorId,
        String authorNickname,
        Long spotId,
        String spotName,
        double latitude,
        double longitude,
        LocalDate visitedDate,
        int nights,
        String content,
        MemoryVisibility visibility,
        MemoryStatus status,
        Instant createdAt,
        Instant updatedAt,
        long likeCount,
        Boolean likedByMe) {}
