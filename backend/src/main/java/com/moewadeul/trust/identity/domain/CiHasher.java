package com.moewadeul.trust.identity.domain;

public interface CiHasher {

    CiHash hash(String ci);
}
