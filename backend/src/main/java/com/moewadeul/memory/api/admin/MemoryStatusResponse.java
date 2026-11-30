package com.moewadeul.memory.api.admin;

import com.moewadeul.common.moderation.ModerationResult;

record MemoryStatusResponse(long memoryId, String status) {

    static MemoryStatusResponse from(ModerationResult result) {
        return new MemoryStatusResponse(result.targetId(), result.status());
    }
}
