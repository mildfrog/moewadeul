package com.moewadeul.basecamp.query;

public record SpotSummaryRow(long spotId, String name, BasecampSpotType type, double lat, double lng) {}
