package com.moewadeul.spot.park.application;

import com.moewadeul.common.module.ModuleApi;
import com.moewadeul.spot.park.domain.ProtectedAreaType;
import java.util.Objects;

@ModuleApi
public record ProtectedAreaCommand(String name, ProtectedAreaType areaType, String multiPolygonWkt) {

    public ProtectedAreaCommand {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(areaType, "areaType");
        Objects.requireNonNull(multiPolygonWkt, "multiPolygonWkt");
    }
}
