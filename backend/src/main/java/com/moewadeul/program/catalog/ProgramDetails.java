package com.moewadeul.program.catalog;

import java.time.Instant;

record ProgramDetails(
        String title,
        String description,
        Long spotId,
        String locationText,
        Instant startAt,
        Instant endAt,
        int capacity,
        int fee,
        Instant applyOpenAt,
        Instant applyCloseAt,
        int paymentDeadlineMinutes,
        boolean overnight) {}
