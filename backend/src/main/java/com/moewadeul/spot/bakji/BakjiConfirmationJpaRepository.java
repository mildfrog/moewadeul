package com.moewadeul.spot.bakji;

import org.springframework.data.jpa.repository.JpaRepository;

interface BakjiConfirmationJpaRepository
        extends JpaRepository<BakjiConfirmation, BakjiConfirmationId>, BakjiConfirmationRepository {

    @Override
    BakjiConfirmation saveAndFlush(BakjiConfirmation confirmation);
}
