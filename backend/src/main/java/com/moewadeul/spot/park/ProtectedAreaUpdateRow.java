package com.moewadeul.spot.park;

import java.time.LocalDate;

record ProtectedAreaUpdateRow(long id, LocalDate sourceDate, String boundaryWkt) {}
