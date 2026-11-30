package com.moewadeul.basecamp.query;

record SpotSummaryRow(long spotId, String name, BasecampSpotType type, double lat, double lng) {}
