package com.moewadeul.trust.identity;

import com.moewadeul.common.profile.Gender;

record IdentityClaim(int birthYear, Gender gender, String demoIdentityKey) {

    @Override
    public String toString() {
        return "IdentityClaim[gender=" + gender + ", birthYear=****, demoIdentityKey=****]";
    }
}
