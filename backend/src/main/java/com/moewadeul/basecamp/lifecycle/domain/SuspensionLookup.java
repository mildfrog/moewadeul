package com.moewadeul.basecamp.lifecycle.domain;

import com.moewadeul.common.module.ModuleApi;

@ModuleApi
public interface SuspensionLookup {

    boolean hasActiveSuspension(long memberId);
}
