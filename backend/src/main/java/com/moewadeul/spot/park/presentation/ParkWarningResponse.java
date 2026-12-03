package com.moewadeul.spot.park.presentation;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.moewadeul.spot.park.domain.ProtectedAreaSource;
import com.moewadeul.spot.park.domain.SpotParkWarning;
import java.time.LocalDate;
import org.springframework.modulith.NamedInterface;

@NamedInterface(name = "api", propagate = false)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ParkWarningResponse(
        boolean warned,
        String areaName,
        ProtectedAreaSource source,
        LocalDate sourceDate,
        String notice,
        String guide) {

    public static ParkWarningResponse from(SpotParkWarning warning) {
        return new ParkWarningResponse(
                warning.warned(),
                warning.areaName(),
                warning.source(),
                warning.sourceDate(),
                warning.notice(),
                warning.guide());
    }
}
