package com.moewadeul.content.review.infrastructure;

import com.moewadeul.content.review.domain.SpotReview;
import com.moewadeul.content.review.domain.SpotReviewRepository;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface SpotReviewJpaRepository extends JpaRepository<SpotReview, Long>, SpotReviewRepository {

    @Override
    SpotReview saveAndFlush(SpotReview review);

    @Override
    Optional<SpotReview> findById(Long id);

    @Override
    void delete(SpotReview review);

    @Override
    void flush();
}
