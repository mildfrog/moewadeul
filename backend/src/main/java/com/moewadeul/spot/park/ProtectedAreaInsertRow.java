package com.moewadeul.spot.park;

import java.time.LocalDate;

record ProtectedAreaInsertRow(
        ProtectedAreaSource source,
        ProtectedAreaType areaType,
        String name,
        LocalDate sourceDate,
        String boundaryWkt) {}
