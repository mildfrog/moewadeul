package com.moewadeul.program.catalog.presentation;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.moewadeul.common.paging.PageSlice;
import com.moewadeul.program.catalog.application.ProgramPageView;
import com.moewadeul.program.catalog.application.ProgramSummary;
import com.moewadeul.program.catalog.domain.ProgramPhase;
import java.time.Instant;
import java.util.List;
import org.jspecify.annotations.Nullable;

record ProgramPageResponse(
        List<ProgramSummaryResponse> content,
        int page,
        int size,
        boolean hasNext,
        @JsonInclude(JsonInclude.Include.NON_NULL) Instant nextApplyOpenAt) {

    static ProgramPageResponse from(ProgramPageView page) {
        PageSlice<ProgramSummaryResponse> slice = page.slice().map(ProgramSummaryResponse::from);
        return new ProgramPageResponse(
                slice.content(), slice.page(), slice.size(), slice.hasNext(), page.nextApplyOpenAt());
    }

    public record ProgramSummaryResponse(
            long programId,
            String title,
            String locationText,
            @Nullable Long spotId,
            Instant startAt,
            Instant endAt,
            Instant applyOpenAt,
            Instant applyCloseAt,
            int capacity,
            int remainingSeats,
            int fee,
            boolean overnight,
            ProgramPhase status) {

        static ProgramSummaryResponse from(ProgramSummary summary) {
            return new ProgramSummaryResponse(
                    summary.programId(),
                    summary.title(),
                    summary.locationText(),
                    summary.spotId(),
                    summary.startAt(),
                    summary.endAt(),
                    summary.applyOpenAt(),
                    summary.applyCloseAt(),
                    summary.capacity(),
                    summary.remainingSeats(),
                    summary.fee(),
                    summary.overnight(),
                    summary.status());
        }
    }
}
