package com.moewadeul.spotdetail.page.infrastructure;

import java.time.LocalDate;

public record SpotConfirmedStayRow(LocalDate startDate, LocalDate endDate, int headcount) {}
