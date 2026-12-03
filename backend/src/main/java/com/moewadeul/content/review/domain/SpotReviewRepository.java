package com.moewadeul.content.review.domain;

import java.util.Optional;
import org.springframework.data.repository.Repository;

public interface SpotReviewRepository extends Repository<SpotReview, Long> {

    SpotReview saveAndFlush(SpotReview review);

    Optional<SpotReview> findById(Long id);

    void delete(SpotReview review);

    void flush();
}
