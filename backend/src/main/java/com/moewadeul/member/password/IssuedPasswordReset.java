package com.moewadeul.member.password;

record IssuedPasswordReset(String email, String token) {

    @Override
    public String toString() {
        return "IssuedPasswordReset[****]";
    }
}
