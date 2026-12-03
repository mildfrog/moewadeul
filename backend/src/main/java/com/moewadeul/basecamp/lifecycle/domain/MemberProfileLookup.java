package com.moewadeul.basecamp.lifecycle.domain;

import com.moewadeul.common.profile.MemberTrustProfile;
import org.springframework.modulith.NamedInterface;

@NamedInterface(name = "api", propagate = false)
public interface MemberProfileLookup {

    MemberTrustProfile findIncludingWithdrawn(long memberId);
}
