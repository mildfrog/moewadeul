package com.moewadeul.member.signup;

import java.time.Instant;

record DisposableEmailDomainAdminResponse(long id, String domain, Instant createdAt) {

    static DisposableEmailDomainAdminResponse from(AdminDisposableEmailDomain domain) {
        return new DisposableEmailDomainAdminResponse(domain.getId(), domain.getDomain(), domain.getCreatedAt());
    }
}
