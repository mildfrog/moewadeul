package com.moewadeul.common.audit;

import org.springframework.data.jpa.repository.JpaRepository;

interface AdminAuditLogJpaRepository extends JpaRepository<AdminAuditLog, Long> {}
