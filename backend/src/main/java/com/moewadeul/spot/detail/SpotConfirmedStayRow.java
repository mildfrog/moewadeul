package com.moewadeul.spot.detail;

import java.time.LocalDate;

record SpotConfirmedStayRow(LocalDate startDate, LocalDate endDate, int headcount) {}
