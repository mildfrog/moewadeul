package com.moewadeul.moderation.review.domain;

import org.springframework.modulith.NamedInterface;

@NamedInterface(name = "api", propagate = false)
public enum ReportTargetKind {
    COMMUNITY_POST,
    COMMUNITY_COMMENT,
    MEMORY,
    BAKJI
}
