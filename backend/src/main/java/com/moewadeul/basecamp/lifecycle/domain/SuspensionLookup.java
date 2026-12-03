package com.moewadeul.basecamp.lifecycle.domain;

import org.springframework.modulith.NamedInterface;

@NamedInterface(name = "api", propagate = false)
public interface SuspensionLookup {

    boolean hasActiveSuspension(long memberId);
}
