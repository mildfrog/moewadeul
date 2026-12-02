package com.moewadeul.trust.sanction.application;

public record SanctionConfirmResult(long sanctionId, long memberId, boolean suspended) {}
