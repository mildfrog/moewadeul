package com.moewadeul.content.review;

import java.util.Optional;

interface SpotReviewRepository {

    SpotReview saveAndFlush(SpotReview review);

    Optional<SpotReview> findById(Long id);

    void delete(SpotReview review);

    void flush();
}
