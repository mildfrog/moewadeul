package com.moewadeul.admin.audit.domain;

import com.moewadeul.common.module.ModuleApi;

@ModuleApi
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
