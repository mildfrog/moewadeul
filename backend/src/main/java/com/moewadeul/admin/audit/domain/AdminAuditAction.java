package com.moewadeul.admin.audit.domain;

import org.springframework.modulith.NamedInterface;

@NamedInterface(name = "api", propagate = false)
public enum AdminAuditAction {
    REPORT_START_REVIEW,
    REPORT_ACTION,
    REPORT_DISMISS,
    SANCTION_LIFT,
    SPOT_HIDE,
    SPOT_RESTORE,
    COMMUNITY_HIDE,
    COMMUNITY_RESTORE,
    MEMORY_HIDE,
    MEMORY_RESTORE,
    SYNC_JOB_RUN,
    PROGRAM_CREATE,
    PROGRAM_UPDATE,
    PROGRAM_CANCEL,
    DISPOSABLE_DOMAIN_ADD,
    DISPOSABLE_DOMAIN_DELETE
}
