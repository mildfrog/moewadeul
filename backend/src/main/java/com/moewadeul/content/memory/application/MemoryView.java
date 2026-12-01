package com.moewadeul.content.memory.application;

import com.moewadeul.common.image.application.ImageView;
import com.moewadeul.content.memory.domain.ApproximateLocation;
import com.moewadeul.content.memory.domain.MemoryStatus;
import com.moewadeul.content.memory.domain.MemoryVisibility;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record MemoryView(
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
