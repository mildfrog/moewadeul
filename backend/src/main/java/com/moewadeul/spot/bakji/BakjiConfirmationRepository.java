package com.moewadeul.spot.bakji;

interface BakjiConfirmationRepository {

    BakjiConfirmation saveAndFlush(BakjiConfirmation confirmation);

    boolean existsBySpotIdAndMemberId(long spotId, long memberId);

    long countBySpotId(long spotId);
}
