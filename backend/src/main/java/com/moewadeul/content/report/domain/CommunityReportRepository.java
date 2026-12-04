package com.moewadeul.content.report.domain;

import java.time.Instant;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface CommunityReportRepository extends Repository<CommunityReport, Long> {

    CommunityReport saveAndFlush(CommunityReport report);

    boolean existsByTargetTypeAndTargetIdAndReporterId(
            CommunityReportTargetType targetType, long targetId, long reporterId);

    long countByTargetTypeAndTargetIdAndReviewedAtIsNull(CommunityReportTargetType targetType, long targetId);

    @Modifying(flushAutomatically = true)
    @Query("UPDATE CommunityReport r SET r.reviewedAt = :now "
            + "WHERE r.targetType = :targetType AND r.targetId = :targetId AND r.reviewedAt IS NULL")
    int markReviewed(
            @Param("targetType") CommunityReportTargetType targetType,
            @Param("targetId") long targetId,
            @Param("now") Instant now);
}
