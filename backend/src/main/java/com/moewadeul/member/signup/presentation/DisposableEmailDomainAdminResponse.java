package com.moewadeul.member.signup.presentation;

import com.moewadeul.member.signup.domain.AdminDisposableEmailDomain;
import java.time.Instant;

record DisposableEmailDomainAdminResponse(long id, String domain, Instant createdAt) {

    static DisposableEmailDomainAdminResponse from(AdminDisposableEmailDomain domain) {
        return new DisposableEmailDomainAdminResponse(domain.getId(), domain.getDomain(), domain.getCreatedAt());
    }
}
