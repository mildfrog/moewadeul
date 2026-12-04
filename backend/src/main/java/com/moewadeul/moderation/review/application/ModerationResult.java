package com.moewadeul.moderation.review.application;

import org.springframework.modulith.NamedInterface;

@NamedInterface(name = "api", propagate = false)
public record ModerationResult(long targetId, String status) {}
