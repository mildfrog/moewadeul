package com.moewadeul.content.report.application;

import com.moewadeul.moderation.review.domain.ContentReportReason;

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
        memoryReportService.report(reporterId, memoryId, spam(content));
    }

    private static ContentReportCommand spam(String content) {
        return new ContentReportCommand(ContentReportReason.SPAM, content);
    }
}
