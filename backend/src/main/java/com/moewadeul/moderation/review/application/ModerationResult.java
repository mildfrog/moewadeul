package com.moewadeul.moderation.review.application;

import com.moewadeul.common.module.ModuleApi;

@ModuleApi
public record ModerationResult(long targetId, String status) {}
