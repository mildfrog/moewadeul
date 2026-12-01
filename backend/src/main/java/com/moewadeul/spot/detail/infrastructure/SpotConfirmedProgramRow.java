package com.moewadeul.spot.detail.infrastructure;

import java.time.Instant;

public record SpotConfirmedProgramRow(Instant startAt, Instant endAt, int headcount) {}
