package com.moewadeul.trip.solo.infrastructure;

import com.moewadeul.trip.solo.domain.SoloTrip;
import com.moewadeul.trip.solo.domain.SoloTripRepository;
import org.springframework.data.jpa.repository.JpaRepository;

interface SoloTripJpaRepository extends JpaRepository<SoloTrip, Long>, SoloTripRepository {}
