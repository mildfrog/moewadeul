package com.moewadeul.trust.identity;

import com.moewadeul.common.profile.Gender;

record VerifiedIdentity(String ci, int birthYear, Gender gender) {

    @Override
    public String toString() {
        return "VerifiedIdentity[ci=****, birthYear=****, gender=" + gender + "]";
    }
}
