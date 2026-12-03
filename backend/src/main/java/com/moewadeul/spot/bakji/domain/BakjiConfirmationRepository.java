package com.moewadeul.spot.bakji.domain;

import org.springframework.data.repository.Repository;

public interface BakjiConfirmationRepository extends Repository<BakjiConfirmation, BakjiConfirmationId> {

    BakjiConfirmation saveAndFlush(BakjiConfirmation confirmation);

    boolean existsBySpotIdAndMemberId(long spotId, long memberId);

    long countBySpotId(long spotId);
}
