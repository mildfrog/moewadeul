package com.moewadeul.spot.bakji.domain;

import java.io.Serializable;

public record BakjiConfirmationId(long spotId, long memberId) implements Serializable {}
