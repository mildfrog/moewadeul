package com.moewadeul.trust.sanction.application;

import com.moewadeul.trust.sanction.domain.SanctionType;

public record SanctionConfirmCommand(
        long targetMemberId, long reportId, SanctionType type, String reason, long adminId) {}
