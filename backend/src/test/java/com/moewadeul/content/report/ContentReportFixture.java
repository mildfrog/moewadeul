package com.moewadeul.content.report;

import com.moewadeul.common.moderation.ContentReportReason;

public class ContentReportFixture {

    private final CommunityReportService communityReportService;
    private final MemoryReportService memoryReportService;

    ContentReportFixture(CommunityReportService communityReportService, MemoryReportService memoryReportService) {
        this.communityReportService = communityReportService;
        this.memoryReportService = memoryReportService;
    }

    public void reportPost(long reporterId, long postId, String content) {
        communityReportService.reportPost(reporterId, postId, spam(content));
    }

    public void reportComment(long reporterId, long commentId, String content) {
        communityReportService.reportComment(reporterId, commentId, spam(content));
    }

    public void reportMemory(long reporterId, long memoryId, String content) {
        memoryReportService.report(reporterId, memoryId, new MemoryReportCommand(ContentReportReason.SPAM, content));
    }

    private static CommunityReportCommand spam(String content) {
        return new CommunityReportCommand(ContentReportReason.SPAM, content);
    }
}
