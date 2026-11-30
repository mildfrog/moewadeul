package com.moewadeul.trust.sanction;

public record SanctionConfirmCommand(
        long targetMemberId, long reportId, SanctionType type, String reason, long adminId) {}
