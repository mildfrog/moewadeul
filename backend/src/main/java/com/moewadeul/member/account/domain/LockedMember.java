package com.moewadeul.member.account.domain;

import com.moewadeul.common.module.ModuleApi;

@ModuleApi
public final class LockedMember {

    private final Member member;

    public LockedMember(Member member) {
        this.member = member;
    }

    public long id() {
        return member.getId();
    }

    public Member member() {
        return member;
    }
}
