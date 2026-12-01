package com.moewadeul.spot.publicspot.infrastructure;

import com.moewadeul.spot.publicspot.domain.PublicSpotColumns;

public record PublicSpotUpdateRow(long spotId, PublicSpotColumns columns) {}
