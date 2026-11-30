package com.moewadeul.trust.sanction;

public record SanctionConfirmResult(long sanctionId, long memberId, boolean suspended) {}
