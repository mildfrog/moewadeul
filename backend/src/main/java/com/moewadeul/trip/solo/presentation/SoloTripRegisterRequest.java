package com.moewadeul.trip.solo.presentation;

import com.moewadeul.trip.solo.application.SoloTripRegisterCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

record SoloTripRegisterRequest(
        @Schema(description = "장소 ID", example = "101") @NotNull(message = "장소를 골라 주세요.")
        Long spotId,

        @Schema(description = "출발일(한국 날짜). 내일부터 60일 안", example = "2026-11-07")
        LocalDate startDate,

        @Schema(description = "종료일(한국 날짜). 출발일의 1~3일 뒤", example = "2026-11-08")
        LocalDate endDate) {

    SoloTripRegisterCommand toCommand() {
        return new SoloTripRegisterCommand(spotId, startDate, endDate);
    }
}
