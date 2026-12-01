package com.moewadeul.spot.bakji.domain;

import java.util.Optional;

public interface BakjiDetailRepository {

    BakjiDetail save(BakjiDetail bakjiDetail);

    Optional<BakjiDetail> findById(Long spotId);
}
