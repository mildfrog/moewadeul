package com.moewadeul.admin.audit;

import com.moewadeul.common.audit.AdminAuditAction;
import java.time.Instant;

record AdminAuditLogRow(
        long auditLogId,
        long adminId,
        AdminAuditAction action,
        String targetType,
        long targetId,
        String detail,
        Instant createdAt) {}
