package com.moewadeul.basecamp.lifecycle.domain;

import com.moewadeul.common.module.ModuleApi;
import com.moewadeul.common.profile.MemberTrustProfile;

@ModuleApi
public interface MemberProfileLookup {

    MemberTrustProfile findIncludingWithdrawn(long memberId);
}
