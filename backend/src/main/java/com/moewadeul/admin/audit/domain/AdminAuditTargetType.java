package com.moewadeul.admin.audit.domain;

import org.springframework.modulith.NamedInterface;

@NamedInterface(name = "api", propagate = false)
public enum AdminAuditTargetType {
    MEMBER_REPORT,
    SANCTION,
    SPOT,
    COMMUNITY_POST,
    COMMUNITY_COMMENT,
    MEMORY,
    PROGRAM,
    SYNC_JOB_RUN,
    DISPOSABLE_EMAIL_DOMAIN
}
