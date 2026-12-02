package com.moewadeul.spot.park.infrastructure;

import com.moewadeul.spot.park.domain.ProtectedAreaSource;
import com.moewadeul.spot.park.domain.ProtectedAreaType;
import java.time.LocalDate;

public record ProtectedAreaInsertRow(
        ProtectedAreaSource source,
        ProtectedAreaType areaType,
        String name,
        LocalDate sourceDate,
        String boundaryWkt) {}
