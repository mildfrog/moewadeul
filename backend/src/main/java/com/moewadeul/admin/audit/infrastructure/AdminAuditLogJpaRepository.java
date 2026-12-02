package com.moewadeul.admin.audit.infrastructure;

import com.moewadeul.admin.audit.domain.AdminAuditLog;
import com.moewadeul.admin.audit.domain.AdminAuditLogRepository;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdminAuditLogJpaRepository extends JpaRepository<AdminAuditLog, Long>, AdminAuditLogRepository {}
