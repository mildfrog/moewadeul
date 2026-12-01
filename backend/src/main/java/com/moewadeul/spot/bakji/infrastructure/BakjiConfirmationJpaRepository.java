package com.moewadeul.spot.bakji.infrastructure;

import com.moewadeul.spot.bakji.domain.BakjiConfirmation;
import com.moewadeul.spot.bakji.domain.BakjiConfirmationId;
import com.moewadeul.spot.bakji.domain.BakjiConfirmationRepository;
import org.springframework.data.jpa.repository.JpaRepository;

interface BakjiConfirmationJpaRepository
        extends JpaRepository<BakjiConfirmation, BakjiConfirmationId>, BakjiConfirmationRepository {

    @Override
    BakjiConfirmation saveAndFlush(BakjiConfirmation confirmation);
}
