package com.moewadeul.spot.publicspot;

import com.moewadeul.common.module.ModuleApi;

@ModuleApi
public record PublicSpotLocation(String externalId, String name, double latitude, double longitude) {}
