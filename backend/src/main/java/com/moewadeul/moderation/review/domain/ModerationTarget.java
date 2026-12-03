package com.moewadeul.moderation.review.domain;

import com.moewadeul.admin.audit.domain.AdminAuditAction;
import com.moewadeul.admin.audit.domain.AdminAuditTargetType;
import java.time.Instant;
import org.springframework.modulith.NamedInterface;

@NamedInterface(name = "api", propagate = false)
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
