package com.moewadeul.spot.moderation.domain;

import com.fasterxml.jackson.annotation.JsonUnwrapped;

public record SpotAuditDetail(
        String spotType, @JsonUnwrapped Object transition) {}
