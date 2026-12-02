package com.moewadeul.admin.audit.domain;

public interface AdminAuditLogRepository {

    <S extends AdminAuditLog> S save(S log);
}
