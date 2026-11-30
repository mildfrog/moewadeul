package com.moewadeul.member.verification;

public record IssuedVerification(String email, String code) {

    @Override
    public String toString() {
        return "IssuedVerification[****]";
    }
}
