package com.moewadeul.spot.bakji;

import java.io.Serializable;

record BakjiConfirmationId(long spotId, long memberId) implements Serializable {}
