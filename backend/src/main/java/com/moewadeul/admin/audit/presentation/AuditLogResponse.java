package com.moewadeul.admin.audit.presentation;

import com.moewadeul.admin.audit.application.AuditLogView;
import com.moewadeul.admin.audit.domain.AdminAuditAction;
import com.moewadeul.admin.audit.domain.AdminAuditTargetType;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import tools.jackson.databind.JsonNode;

record AuditLogResponse(
        long auditLogId,
        long adminId,
        AdminAuditAction action,
        AdminAuditTargetType targetType,
        long targetId,
        @Schema(implementation = Map.class) @Nullable JsonNode detail,
        Instant createdAt) {

    static AuditLogResponse from(AuditLogView view) {
        return new AuditLogResponse(
                view.auditLogId(),
                view.adminId(),
                view.action(),
                view.targetType(),
                view.targetId(),
                view.detail(),
                view.createdAt());
    }
}
