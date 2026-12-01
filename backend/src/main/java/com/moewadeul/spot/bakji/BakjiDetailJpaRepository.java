package com.moewadeul.spot.bakji;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface BakjiDetailJpaRepository extends JpaRepository<BakjiDetail, Long>, BakjiDetailRepository {

    @Override
    BakjiDetail save(BakjiDetail bakjiDetail);

    @Override
    Optional<BakjiDetail> findById(Long spotId);
}
