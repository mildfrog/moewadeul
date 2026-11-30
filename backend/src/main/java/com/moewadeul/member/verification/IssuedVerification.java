package com.moewadeul.member.verification;

record IssuedVerification(String email, String code) {

    @Override
    public String toString() {
        return "IssuedVerification[****]";
    }
}
