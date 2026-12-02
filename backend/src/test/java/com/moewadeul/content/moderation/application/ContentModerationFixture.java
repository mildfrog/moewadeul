package com.moewadeul.content.moderation.application;

import com.moewadeul.moderation.review.application.ModerationResult;

public class ContentModerationFixture {

    private final CommunityModerationService communityModerationService;
    private final MemoryModerationService memoryModerationService;

    ContentModerationFixture(
            CommunityModerationService communityModerationService, MemoryModerationService memoryModerationService) {
        this.communityModerationService = communityModerationService;
        this.memoryModerationService = memoryModerationService;
    }

    public ModerationResult hidePost(long postId, long adminId) {
        return communityModerationService.hidePost(postId, adminId);
    }

    public ModerationResult hideComment(long commentId, long adminId) {
        return communityModerationService.hideComment(commentId, adminId);
    }

    public ModerationResult hideMemory(long memoryId, long adminId) {
        return memoryModerationService.hide(memoryId, adminId);
    }
}
