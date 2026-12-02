package com.moewadeul.content.moderation.application;

import com.moewadeul.common.image.ImageView;
import com.moewadeul.common.paging.PageSlice;
import com.moewadeul.content.comment.domain.CommunityCommentStatus;
import com.moewadeul.content.moderation.domain.AdminCommunityAuthor;
import com.moewadeul.content.moderation.infrastructure.AdminCommunityCommentRow;
import com.moewadeul.content.moderation.infrastructure.AdminCommunityMapper;
import com.moewadeul.content.moderation.infrastructure.AdminCommunityPostRow;
import com.moewadeul.content.post.application.CommunityImageReader;
import com.moewadeul.content.post.domain.CommunityPostStatus;
import com.moewadeul.content.report.domain.CommunityReportTargetType;
import com.moewadeul.moderation.review.domain.ContentReportReason;
import com.moewadeul.moderation.review.domain.ModerationStatus;
import com.moewadeul.moderation.review.domain.RecentReport;
import com.moewadeul.moderation.review.domain.ReportReasonCount;
import com.moewadeul.moderation.review.infrastructure.RecentReportRow;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AdminCommunityQueryService {

    private final AdminCommunityMapper adminCommunityMapper;
    private final CommunityImageReader communityImageReader;

    @Transactional(readOnly = true)
    public PageSlice<AdminCommunityPostSummary> listPosts(String status, int page, int size) {
        CommunityPostStatus postStatus = ModerationStatus.parseReviewable(CommunityPostStatus.class, status);
        List<AdminCommunityPostRow> rows =
                adminCommunityMapper.selectPosts(postStatus, PageSlice.offsetOf(page, size), PageSlice.fetchSize(size));
        PageSlice<AdminCommunityPostRow> slice = PageSlice.of(rows, page, size);
        List<Long> postIds =
                slice.content().stream().map(AdminCommunityPostRow::postId).toList();
        Map<Long, List<RecentReport>> recent = readRecentReports(CommunityReportTargetType.POST, postIds);
        Map<Long, Map<String, Long>> reasonCounts = readReasonCounts(CommunityReportTargetType.POST, postIds);
        Map<Long, List<ImageView>> images = communityImageReader.readByPostIds(postIds);
        return slice.map(row -> new AdminCommunityPostSummary(
                row.postId(),
                row.title(),
                row.content(),
                new AdminCommunityAuthor(row.authorId(), row.authorNickname()),
                images.getOrDefault(row.postId(), List.of()),
                row.status(),
                row.reportCount(),
                reasonCounts.get(row.postId()),
                recent.getOrDefault(row.postId(), List.of()),
                row.statusChangedAt()));
    }

    @Transactional(readOnly = true)
    public PageSlice<AdminCommunityCommentSummary> listComments(String status, int page, int size) {
        CommunityCommentStatus commentStatus = ModerationStatus.parseReviewable(CommunityCommentStatus.class, status);
        List<AdminCommunityCommentRow> rows = adminCommunityMapper.selectComments(
                commentStatus, PageSlice.offsetOf(page, size), PageSlice.fetchSize(size));
        PageSlice<AdminCommunityCommentRow> slice = PageSlice.of(rows, page, size);
        List<Long> commentIds = slice.content().stream()
                .map(AdminCommunityCommentRow::commentId)
                .toList();
        Map<Long, List<RecentReport>> recent = readRecentReports(CommunityReportTargetType.COMMENT, commentIds);
        Map<Long, Map<String, Long>> reasonCounts = readReasonCounts(CommunityReportTargetType.COMMENT, commentIds);
        return slice.map(row -> new AdminCommunityCommentSummary(
                row.commentId(),
                row.postId(),
                row.postStatus(),
                row.content(),
                new AdminCommunityAuthor(row.authorId(), row.authorNickname()),
                row.status(),
                row.reportCount(),
                reasonCounts.get(row.commentId()),
                recent.getOrDefault(row.commentId(), List.of()),
                row.statusChangedAt()));
    }

    private Map<Long, Map<String, Long>> readReasonCounts(CommunityReportTargetType targetType, List<Long> targetIds) {
        List<ReportReasonCount> counts =
                targetIds.isEmpty() ? List.of() : adminCommunityMapper.selectReasonCounts(targetType, targetIds);
        return ReportReasonCount.byTarget(ContentReportReason.class, targetIds, counts);
    }

    private Map<Long, List<RecentReport>> readRecentReports(
            CommunityReportTargetType targetType, List<Long> targetIds) {
        if (targetIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return RecentReportRow.byTarget(adminCommunityMapper.selectRecentReports(targetType, targetIds));
    }
}
