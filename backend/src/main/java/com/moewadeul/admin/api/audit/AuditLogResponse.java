package com.moewadeul.admin.api.audit;

import com.moewadeul.admin.application.audit.AuditLogView;
import com.moewadeul.common.audit.AdminAuditAction;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import tools.jackson.databind.JsonNode;

record AuditLogResponse(
        long auditLogId,
        long adminId,
        AdminAuditAction action,
        String targetType,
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
