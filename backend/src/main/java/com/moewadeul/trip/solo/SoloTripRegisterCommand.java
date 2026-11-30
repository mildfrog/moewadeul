package com.moewadeul.trip.solo;

import java.time.LocalDate;

public record SoloTripRegisterCommand(long spotId, LocalDate startDate, LocalDate endDate) {}
