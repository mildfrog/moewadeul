package com.moewadeul.basecamp.membership.application;

public record BasecampApplyCommand(long basecampId, long memberId, String message) {}
