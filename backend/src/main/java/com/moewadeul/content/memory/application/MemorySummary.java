package com.moewadeul.content.memory.application;

import com.moewadeul.content.memory.domain.MemoryStatus;
import com.moewadeul.content.memory.domain.MemoryVisibility;
import java.time.Instant;
import java.time.LocalDate;

public record MemorySummary(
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
        String thumbnailUrl,
        long imageCount,
        long likeCount,
        Instant createdAt) {}
