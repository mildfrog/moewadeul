package com.moewadeul.spot.park.infrastructure;

import com.moewadeul.spot.park.domain.ProtectedAreaType;

public record ProtectedAreaKeyRow(long id, ProtectedAreaType areaType, String name) {}
