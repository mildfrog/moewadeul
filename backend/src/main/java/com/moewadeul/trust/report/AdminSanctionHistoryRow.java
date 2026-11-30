package com.moewadeul.trust.report;

import com.moewadeul.trust.sanction.SanctionStatus;
import com.moewadeul.trust.sanction.SanctionType;
import java.time.Instant;

public record AdminSanctionHistoryRow(
        long sanctionId,
        SanctionType type,
        Integer level,
        SanctionStatus status,
        String reason,
        Instant startsAt,
        Instant endsAt,
        Instant liftedAt) {}
