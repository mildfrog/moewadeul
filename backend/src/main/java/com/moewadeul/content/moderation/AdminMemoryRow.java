package com.moewadeul.content.moderation;

import com.moewadeul.content.memory.MemoryStatus;
import java.time.Instant;
import java.time.LocalDate;

record AdminMemoryRow(
        long memoryId,
        long authorId,
        String authorNickname,
        double latitude,
        double longitude,
        LocalDate visitedDate,
        int nights,
        String content,
        MemoryStatus status,
        long reportCount,
        Instant statusChangedAt) {}
