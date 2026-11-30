package com.moewadeul.spot.park;

import java.time.LocalDate;

public record ProtectedAreaEvidenceRow(String name, ProtectedAreaSource source, LocalDate sourceDate) {}
