package com.moewadeul.spot.park;

import java.time.LocalDate;

public record ProtectedAreaInsertRow(
        ProtectedAreaSource source,
        ProtectedAreaType areaType,
        String name,
        LocalDate sourceDate,
        String boundaryWkt) {}
