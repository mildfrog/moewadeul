package com.moewadeul.content.review.infrastructure;

import com.moewadeul.content.review.domain.SpotReview;
import com.moewadeul.content.review.domain.SpotReviewRepository;
import org.springframework.data.jpa.repository.JpaRepository;

interface SpotReviewJpaRepository extends JpaRepository<SpotReview, Long>, SpotReviewRepository {}
