package com.moewadeul.spot.publicspot.application;

import com.moewadeul.spot.publicspot.domain.PublicSpotOperatingStatus;
import com.moewadeul.spot.publicspot.domain.PublicSpotSetting;
import java.time.LocalDate;
import java.util.Map;
import java.util.Set;
import org.springframework.modulith.NamedInterface;

@NamedInterface(name = "api", propagate = false)
public record PublicSpotCommand(
        String externalId,
        String name,
        double latitude,
        double longitude,
        String address,
        String category,
        Map<String, String> facilities,
        String phone,
        String homepage,
        PublicSpotOperatingStatus operatingStatus,
        LocalDate closedFrom,
        LocalDate closedUntil,
        LocalDate sourceDate,
        Set<PublicSpotSetting> settings) {

    public PublicSpotCommand {
        settings = settings == null ? Set.of() : Set.copyOf(settings);
    }
}
