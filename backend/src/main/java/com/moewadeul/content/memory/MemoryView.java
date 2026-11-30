package com.moewadeul.content.memory;

import com.moewadeul.common.image.application.ImageView;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

record MemoryView(
        long memoryId,
        long authorId,
        String authorNickname,
        Long spotId,
        String spotName,
        Double latitude,
        Double longitude,
        ApproximateLocation approximate,
        LocalDate visitedDate,
        int nights,
        String content,
        MemoryVisibility visibility,
        MemoryStatus status,
        List<ImageView> images,
        Instant createdAt,
        Instant updatedAt,
        long likeCount,
        Boolean likedByMe,
        boolean viewedByAuthor) {}
