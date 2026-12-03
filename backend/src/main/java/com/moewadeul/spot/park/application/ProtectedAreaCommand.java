package com.moewadeul.spot.park.application;

import com.moewadeul.spot.park.domain.ProtectedAreaType;
import java.util.Objects;
import org.springframework.modulith.NamedInterface;

@NamedInterface(name = "api", propagate = false)
public record ProtectedAreaCommand(String name, ProtectedAreaType areaType, String multiPolygonWkt) {

    public ProtectedAreaCommand {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(areaType, "areaType");
        Objects.requireNonNull(multiPolygonWkt, "multiPolygonWkt");
    }
}
