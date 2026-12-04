package com.moewadeul.admin.audit.application;

import com.moewadeul.admin.audit.domain.AdminAuditAction;
import com.moewadeul.admin.audit.domain.AdminAuditLog;
import com.moewadeul.admin.audit.domain.AdminAuditLogRepository;
import com.moewadeul.admin.audit.domain.AdminAuditTargetType;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.modulith.NamedInterface;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@NamedInterface(name = "api", propagate = false)
@Component
@RequiredArgsConstructor
public class AdminAuditRecorder {

    private final AdminAuditLogRepository adminAuditLogRepository;
    private final JsonMapper jsonMapper;
    private final Clock clock;

    @Transactional(propagation = Propagation.MANDATORY)
    public void record(
            long adminId, AdminAuditAction action, AdminAuditTargetType targetType, long targetId, Object detail) {
        String detailJson = detail == null ? null : toJson(detail);
        adminAuditLogRepository.save(
                AdminAuditLog.record(adminId, action, targetType, targetId, detailJson, Instant.now(clock)));
    }

    private String toJson(Object detail) {
        try {
            return jsonMapper.writeValueAsString(detail);
        } catch (JacksonException e) {
            throw new IllegalArgumentException(
                    "감사 로그 detail을 JSON으로 바꿀 수 없습니다. detail 타입="
                            + detail.getClass().getName(),
                    e);
        }
    }
}
