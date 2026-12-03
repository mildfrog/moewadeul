package com.moewadeul.spot.bakji.domain;

import java.util.Optional;
import org.springframework.data.repository.Repository;

public interface BakjiDetailRepository extends Repository<BakjiDetail, Long> {

    BakjiDetail save(BakjiDetail bakjiDetail);

    Optional<BakjiDetail> findById(Long spotId);
}
