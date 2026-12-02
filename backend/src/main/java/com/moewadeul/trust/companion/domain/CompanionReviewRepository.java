package com.moewadeul.trust.companion.domain;

import java.util.Optional;

public interface CompanionReviewRepository {

    CompanionReview saveAndFlush(CompanionReview review);

    Optional<CompanionReview> findById(Long id);
}
