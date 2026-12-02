package com.moewadeul.trip.solo.application;

import java.time.LocalDate;

public record SoloTripRegisterCommand(long spotId, LocalDate startDate, LocalDate endDate) {}
