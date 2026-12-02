package com.moewadeul.content.moderation.application;

import com.moewadeul.admin.audit.domain.AdminAuditAction;
import com.moewadeul.admin.audit.domain.AdminAuditTargetType;
import com.moewadeul.common.error.BusinessException;
import com.moewadeul.content.comment.domain.CommunityComment;
import com.moewadeul.content.comment.domain.CommunityCommentRepository;
import com.moewadeul.content.post.domain.CommunityPost;
import com.moewadeul.content.post.domain.CommunityPostRepository;
import com.moewadeul.content.report.domain.CommunityReportRepository;
import com.moewadeul.content.report.domain.CommunityReportTargetType;
import com.moewadeul.moderation.review.application.AdminModeration;
import com.moewadeul.moderation.review.application.ModerationResult;
import com.moewadeul.moderation.review.domain.Moderatable;
import com.moewadeul.moderation.review.domain.ModerationTarget;
import java.time.Instant;
import java.util.Optional;
import java.util.function.LongFunction;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CommunityModerationService {

    private final CommunityPostRepository communityPostRepository;
    private final CommunityCommentRepository communityCommentRepository;
    private final CommunityReportRepository communityReportRepository;
    private final AdminModeration adminModeration;

    private final ModerationTarget<CommunityPost> postTarget = new CommunityTarget<>(
            AdminAuditTargetType.COMMUNITY_POST, CommunityReportTargetType.POST, this::lockAlivePost);

    private final ModerationTarget<CommunityComment> commentTarget = new CommunityTarget<>(
            AdminAuditTargetType.COMMUNITY_COMMENT, CommunityReportTargetType.COMMENT, this::lockAliveComment);

    @Transactional
    public ModerationResult hidePost(long postId, long adminId) {
        return adminModeration.hide(postTarget, postId, adminId);
    }

    @Transactional
    public ModerationResult restorePost(long postId, long adminId) {
        return adminModeration.restore(postTarget, postId, adminId);
    }

    @Transactional
    public ModerationResult hideComment(long commentId, long adminId) {
        return adminModeration.hide(commentTarget, commentId, adminId);
    }

    @Transactional
    public ModerationResult restoreComment(long commentId, long adminId) {
        return adminModeration.restore(commentTarget, commentId, adminId);
    }

    private Optional<CommunityPost> lockAlivePost(long postId) {
        return communityPostRepository.findByIdForUpdate(postId).filter(post -> !post.isDeleted());
    }

    private Optional<CommunityComment> lockAliveComment(long commentId) {
        return communityCommentRepository.findByIdForUpdate(commentId).filter(comment -> !comment.isDeleted());
    }

    private final class CommunityTarget<T extends Moderatable> implements ModerationTarget<T> {

        private final AdminAuditTargetType auditTargetType;
        private final CommunityReportTargetType reportTargetType;
        private final LongFunction<Optional<T>> lockAlive;

        CommunityTarget(
                AdminAuditTargetType auditTargetType,
                CommunityReportTargetType reportTargetType,
                LongFunction<Optional<T>> lockAlive) {
            this.auditTargetType = auditTargetType;
            this.reportTargetType = reportTargetType;
            this.lockAlive = lockAlive;
        }

        @Override
        public T lock(long id) {
            return lockAlive.apply(id).orElseThrow(BusinessException::notFound);
        }

        @Override
        public AdminAuditAction hideAction() {
            return AdminAuditAction.COMMUNITY_HIDE;
        }

        @Override
        public AdminAuditAction restoreAction() {
            return AdminAuditAction.COMMUNITY_RESTORE;
        }

        @Override
        public AdminAuditTargetType auditTargetType() {
            return auditTargetType;
        }

        @Override
        public int markReviewed(long targetId, Instant now) {
            return communityReportRepository.markReviewed(reportTargetType, targetId, now);
        }
    }
}
