package com.moewadeul.spot.park.infrastructure;

import java.time.LocalDate;

public record ProtectedAreaUpdateRow(long id, LocalDate sourceDate, String boundaryWkt) {}
