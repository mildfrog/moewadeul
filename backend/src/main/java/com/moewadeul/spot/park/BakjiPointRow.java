package com.moewadeul.spot.park;

public record BakjiPointRow(long id, double lat, double lng, boolean parkWarning, long version) {}
