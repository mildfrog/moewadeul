package com.moewadeul.spot.detail.infrastructure;

import java.time.LocalDate;

public record SpotConfirmedStayRow(LocalDate startDate, LocalDate endDate, int headcount) {}
