package com.moewadeul.spot.bakji.infrastructure;

import com.moewadeul.spot.park.domain.ProtectedAreaSource;
import java.time.LocalDate;

public record ProtectedAreaEvidenceRow(String name, ProtectedAreaSource source, LocalDate sourceDate) {}
