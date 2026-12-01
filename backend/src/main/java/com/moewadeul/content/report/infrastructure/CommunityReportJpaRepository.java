package com.moewadeul.content.report.infrastructure;

import com.moewadeul.content.report.domain.CommunityReport;
import com.moewadeul.content.report.domain.CommunityReportRepository;
import com.moewadeul.content.report.domain.CommunityReportTargetType;
import java.time.Instant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface CommunityReportJpaRepository extends JpaRepository<CommunityReport, Long>, CommunityReportRepository {

    @Override
    CommunityReport saveAndFlush(CommunityReport report);

    @Override
    @Modifying(flushAutomatically = true)
    @Query("UPDATE CommunityReport r SET r.reviewedAt = :now "
            + "WHERE r.targetType = :targetType AND r.targetId = :targetId AND r.reviewedAt IS NULL")
    int markReviewed(
            @Param("targetType") CommunityReportTargetType targetType,
            @Param("targetId") long targetId,
            @Param("now") Instant now);
}
