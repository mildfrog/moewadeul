package com.moewadeul.spot.detail;

import java.time.Instant;

record SpotConfirmedProgramRow(Instant startAt, Instant endAt, int headcount) {}
