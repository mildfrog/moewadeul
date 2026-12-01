package com.moewadeul.member.verification.domain;

public record IssuedVerification(String email, String code) {

    @Override
    public String toString() {
        return "IssuedVerification[****]";
    }
}
