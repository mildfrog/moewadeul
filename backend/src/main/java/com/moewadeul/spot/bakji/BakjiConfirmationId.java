package com.moewadeul.spot.bakji;

import java.io.Serializable;

public record BakjiConfirmationId(long spotId, long memberId) implements Serializable {}
