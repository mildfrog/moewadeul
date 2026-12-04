package com.moewadeul.spot.bakji.domain;

import java.time.Instant;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface BakjiReportRepository extends Repository<BakjiReport, Long> {

    BakjiReport saveAndFlush(BakjiReport report);

    boolean existsBySpotIdAndReporterId(long spotId, long reporterId);

    long countBySpotId(long spotId);

    long countBySpotIdAndReviewedAtIsNull(long spotId);

    // flushAutomatically만 켠다. clearAutomatically를 켜면 아직 플러시하지 않은 장소 상태 변경까지 영속성 컨텍스트에서 버린다.
    @Modifying(flushAutomatically = true)
    @Query("UPDATE BakjiReport r SET r.reviewedAt = :now WHERE r.spotId = :spotId AND r.reviewedAt IS NULL")
    int markReviewed(@Param("spotId") long spotId, @Param("now") Instant now);
}
