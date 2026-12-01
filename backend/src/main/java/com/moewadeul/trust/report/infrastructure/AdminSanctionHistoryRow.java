package com.moewadeul.trust.report.infrastructure;

import com.moewadeul.trust.sanction.domain.SanctionStatus;
import com.moewadeul.trust.sanction.domain.SanctionType;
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
