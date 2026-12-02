package com.moewadeul.moderation.review.domain;

import com.moewadeul.admin.audit.domain.AdminAuditAction;
import com.moewadeul.admin.audit.domain.AdminAuditTargetType;
import com.moewadeul.common.module.ModuleApi;
import java.time.Instant;

@ModuleApi
public interface ModerationTarget<T extends Moderatable> {

    AdminAuditAction hideAction();

    AdminAuditAction restoreAction();

    AdminAuditTargetType auditTargetType();

    T lock(long targetId);

    default boolean canBeHidden(T target) {
        return true;
    }

    int markReviewed(long targetId, Instant now);

    default void afterHide(T target, Instant now) {}

    default void afterRestore(T target, Instant now) {}

    default Object auditDetail(T target, Object transition) {
        return transition;
    }
}
