package com.moewadeul.member.account.domain;

public record Nickname(String value) {

    public Nickname {
        Member.requireValidNickname(value);
    }
}
