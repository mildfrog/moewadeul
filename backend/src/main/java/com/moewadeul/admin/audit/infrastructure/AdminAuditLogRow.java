package com.moewadeul.admin.audit.infrastructure;

import com.moewadeul.common.audit.AdminAuditAction;
import com.moewadeul.common.audit.AdminAuditTargetType;
import java.time.Instant;

public record AdminAuditLogRow(
        long auditLogId,
        long adminId,
        AdminAuditAction action,
        AdminAuditTargetType targetType,
        long targetId,
        String detail,
        Instant createdAt) {}
