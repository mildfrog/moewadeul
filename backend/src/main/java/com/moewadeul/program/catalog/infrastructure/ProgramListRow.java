package com.moewadeul.program.catalog.infrastructure;

import com.moewadeul.program.catalog.domain.ProgramStatus;
import java.time.Instant;

public record ProgramListRow(
        long programId,
        String title,
        String locationText,
        Long spotId,
        Instant startAt,
        Instant endAt,
        Instant applyOpenAt,
        Instant applyCloseAt,
        int capacity,
        int remainingSeats,
        int fee,
        boolean overnight,
        ProgramStatus status) {}
