package com.moewadeul.trip.solo;

import java.time.LocalDate;

record SoloTripRegisterCommand(long spotId, LocalDate startDate, LocalDate endDate) {}
