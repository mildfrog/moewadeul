package com.moewadeul.trust.companion.domain;

import java.util.Optional;
import org.springframework.data.repository.Repository;

public interface CompanionReviewRepository extends Repository<CompanionReview, Long> {

    CompanionReview saveAndFlush(CompanionReview review);

    Optional<CompanionReview> findById(Long id);
}
