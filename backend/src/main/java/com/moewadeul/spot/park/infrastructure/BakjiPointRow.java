package com.moewadeul.spot.park.infrastructure;

public record BakjiPointRow(long id, double lat, double lng, boolean parkWarning, long version) {}
