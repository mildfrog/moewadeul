package com.moewadeul.admin.audit;

import com.moewadeul.common.audit.AdminAuditAction;
import com.moewadeul.common.audit.AdminAuditTargetType;
import java.time.Instant;

record AdminAuditLogRow(
        long auditLogId,
        long adminId,
        AdminAuditAction action,
        AdminAuditTargetType targetType,
        long targetId,
        String detail,
        Instant createdAt) {}
