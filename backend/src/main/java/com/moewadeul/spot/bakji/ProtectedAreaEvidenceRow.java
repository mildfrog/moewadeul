package com.moewadeul.spot.bakji;

import com.moewadeul.spot.park.ProtectedAreaSource;
import java.time.LocalDate;

public record ProtectedAreaEvidenceRow(String name, ProtectedAreaSource source, LocalDate sourceDate) {}
