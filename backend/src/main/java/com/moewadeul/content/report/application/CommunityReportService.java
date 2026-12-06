package com.moewadeul.content.report.application;

import com.moewadeul.common.error.BusinessException;
import com.moewadeul.content.comment.domain.CommunityComment;
import com.moewadeul.content.comment.domain.CommunityCommentRepository;
import com.moewadeul.content.post.domain.CommunityErrorCode;
import com.moewadeul.content.post.domain.CommunityPost;
import com.moewadeul.content.post.domain.CommunityPostRepository;
import com.moewadeul.content.report.domain.CommunityReport;
import com.moewadeul.content.report.domain.CommunityReportRepository;
import com.moewadeul.content.report.domain.CommunityReportTargetType;
import com.moewadeul.moderation.review.application.ReportQueue;
import com.moewadeul.moderation.review.domain.ReportIntake;
import com.moewadeul.moderation.review.domain.ReportTargetKind;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CommunityReportService {

    private static final ReportIntake REPORT_INTAKE =
            new ReportIntake("uk_community_report_target_reporter", CommunityErrorCode.COMMUNITY_ALREADY_REPORTED);

    private final CommunityPostRepository communityPostRepository;
    private final CommunityCommentRepository communityCommentRepository;
    private final CommunityReportRepository communityReportRepository;
    private final ReportQueue reportQueue;
    private final Clock clock;

    @Transactional
    public void reportPost(long memberId, long postId, ContentReportCommand command) {
        reportQueue.enter(ReportTargetKind.COMMUNITY_POST, postId);
        CommunityPost post = communityPostRepository
                .findById(postId)
                .filter(CommunityPost::isActive)
                .orElseThrow(BusinessException::notFound);
        long unreviewedReportCount = saveReport(CommunityReportTargetType.POST, post.getId(), memberId, command);
        if (reportQueue.lockIfReachesPendingReview(post, unreviewedReportCount)) {
            post.receiveReport(unreviewedReportCount, clock.instant());
        }
    }

    @Transactional
    public void reportComment(long memberId, long commentId, ContentReportCommand command) {
        reportQueue.enter(ReportTargetKind.COMMUNITY_COMMENT, commentId);
        CommunityComment comment = communityCommentRepository
                .findById(commentId)
                .filter(CommunityComment::isActive)
                .orElseThrow(BusinessException::notFound);
        communityPostRepository
                .findByIdForShare(comment.getPostId())
                .filter(CommunityPost::isActive)
                .orElseThrow(BusinessException::notFound);
        long unreviewedReportCount = saveReport(CommunityReportTargetType.COMMENT, comment.getId(), memberId, command);
        if (reportQueue.lockIfReachesPendingReview(comment, unreviewedReportCount)) {
            comment.receiveReport(unreviewedReportCount, clock.instant());
        }
    }

    private long saveReport(
            CommunityReportTargetType targetType, long targetId, long memberId, ContentReportCommand command) {
        return REPORT_INTAKE.accept(
                () -> communityReportRepository.existsByTargetTypeAndTargetIdAndReporterId(
                        targetType, targetId, memberId),
                () -> communityReportRepository.saveAndFlush(CommunityReport.of(
                        targetType, targetId, memberId, command.reason(), command.content(), clock.instant())),
                () -> communityReportRepository.countByTargetTypeAndTargetIdAndReviewedAtIsNull(targetType, targetId));
    }
}
