package com.moewadeul.spotdetail.page.infrastructure;

import java.time.Instant;

public record SpotConfirmedProgramRow(Instant startAt, Instant endAt, int headcount) {}
