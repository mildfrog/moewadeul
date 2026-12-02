package com.moewadeul.admin.audit.application;

import com.moewadeul.common.audit.AdminAuditAction;
import com.moewadeul.common.audit.AdminAuditTargetType;
import java.time.Instant;
import tools.jackson.databind.JsonNode;

public record AuditLogView(
        long auditLogId,
        long adminId,
        AdminAuditAction action,
        AdminAuditTargetType targetType,
        long targetId,
        JsonNode detail,
        Instant createdAt) {}
