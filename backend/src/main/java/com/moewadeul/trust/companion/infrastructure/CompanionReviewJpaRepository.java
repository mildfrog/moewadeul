package com.moewadeul.trust.companion.infrastructure;

import com.moewadeul.trust.companion.domain.CompanionReview;
import com.moewadeul.trust.companion.domain.CompanionReviewRepository;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface CompanionReviewJpaRepository extends JpaRepository<CompanionReview, Long>, CompanionReviewRepository {

    @Override
    CompanionReview saveAndFlush(CompanionReview review);

    @Override
    Optional<CompanionReview> findById(Long id);
}
