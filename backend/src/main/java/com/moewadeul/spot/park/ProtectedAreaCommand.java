package com.moewadeul.spot.park;

import com.moewadeul.common.module.ModuleApi;
import java.util.Objects;

@ModuleApi
public record ProtectedAreaCommand(String name, ProtectedAreaType areaType, String multiPolygonWkt) {

    public ProtectedAreaCommand {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(areaType, "areaType");
        Objects.requireNonNull(multiPolygonWkt, "multiPolygonWkt");
    }
}
