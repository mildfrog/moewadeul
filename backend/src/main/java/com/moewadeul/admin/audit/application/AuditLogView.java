package com.moewadeul.admin.audit.application;

import com.moewadeul.admin.audit.domain.AdminAuditAction;
import com.moewadeul.admin.audit.domain.AdminAuditTargetType;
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
