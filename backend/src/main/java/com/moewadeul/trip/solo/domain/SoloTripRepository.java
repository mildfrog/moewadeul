package com.moewadeul.trip.solo.domain;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.repository.Repository;

public interface SoloTripRepository extends Repository<SoloTrip, Long> {

    SoloTrip saveAndFlush(SoloTrip trip);

    Optional<SoloTrip> findById(Long id);

    void delete(SoloTrip trip);

    List<SoloTrip> findByMemberIdAndEndDateAfter(long memberId, LocalDate date);
}
