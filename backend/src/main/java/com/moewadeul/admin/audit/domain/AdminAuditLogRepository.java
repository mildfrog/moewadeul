package com.moewadeul.admin.audit.domain;

import org.springframework.data.repository.Repository;

public interface AdminAuditLogRepository extends Repository<AdminAuditLog, Long> {

    <S extends AdminAuditLog> S save(S log);
}
