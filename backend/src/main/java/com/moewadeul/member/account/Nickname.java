package com.moewadeul.member.account;

public record Nickname(String value) {

    public Nickname {
        Member.requireValidNickname(value);
    }
}
