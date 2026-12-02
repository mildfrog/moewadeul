package com.moewadeul.admin.audit.infrastructure;

import com.moewadeul.admin.audit.domain.AdminAuditAction;
import com.moewadeul.admin.audit.domain.AdminAuditTargetType;
import java.time.Instant;

public record AdminAuditLogRow(
        long auditLogId,
        long adminId,
        AdminAuditAction action,
        AdminAuditTargetType targetType,
        long targetId,
        String detail,
        Instant createdAt) {}
