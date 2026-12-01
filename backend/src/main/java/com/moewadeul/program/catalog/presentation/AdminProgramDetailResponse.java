package com.moewadeul.program.catalog.presentation;

import com.moewadeul.program.catalog.domain.ProgramDetail;
import java.time.Instant;
import org.jspecify.annotations.Nullable;

record AdminProgramDetailResponse(
        long programId,
        String title,
        String description,
        String locationText,
        @Nullable Long spotId,
        Instant startAt,
        Instant endAt,
        Instant applyOpenAt,
        Instant applyCloseAt,
        int capacity,
        int remainingSeats,
        int fee,
        int paymentDeadlineMinutes,
        boolean overnight,
        String status) {

    static AdminProgramDetailResponse from(ProgramDetail detail) {
        return new AdminProgramDetailResponse(
                detail.programId(),
                detail.title(),
                detail.description(),
                detail.locationText(),
                detail.spotId(),
                detail.startAt(),
                detail.endAt(),
                detail.applyOpenAt(),
                detail.applyCloseAt(),
                detail.capacity(),
                detail.remainingSeats(),
                detail.fee(),
                detail.paymentDeadlineMinutes(),
                detail.overnight(),
                detail.status());
    }
}
