package com.moewadeul.spot.bakji.infrastructure;

import com.moewadeul.spot.bakji.domain.BakjiDetail;
import com.moewadeul.spot.bakji.domain.BakjiDetailRepository;
import org.springframework.data.jpa.repository.JpaRepository;

interface BakjiDetailJpaRepository extends JpaRepository<BakjiDetail, Long>, BakjiDetailRepository {}
