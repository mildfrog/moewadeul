package com.moewadeul.basecamp.query.infrastructure;

import com.moewadeul.basecamp.query.domain.BasecampSpotType;

public record SpotSummaryRow(long spotId, String name, BasecampSpotType type, double lat, double lng) {}
