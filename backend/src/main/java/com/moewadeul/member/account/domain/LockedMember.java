package com.moewadeul.member.account.domain;

import com.moewadeul.common.module.ModuleApi;
import java.time.Instant;

@ModuleApi
public final class LockedMember {

    private final Member member;

    public LockedMember(Member member) {
        this.member = member;
    }

    public long id() {
        return member.getId();
    }

    public void suspendTemporarily(Instant until, Instant now) {
        member.suspendTemporarily(until, now);
    }

    public void suspendPermanently(Instant now) {
        member.suspendPermanently(now);
    }

    public void resyncSuspension(boolean permanent, Instant latestEnd, Instant now) {
        member.resyncSuspension(permanent, latestEnd, now);
    }
}
