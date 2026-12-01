package com.moewadeul.member.password.domain;

public record IssuedPasswordReset(String email, String token) {

    @Override
    public String toString() {
        return "IssuedPasswordReset[****]";
    }
}
