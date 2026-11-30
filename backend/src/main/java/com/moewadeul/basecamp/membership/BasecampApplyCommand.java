package com.moewadeul.basecamp.membership;

public record BasecampApplyCommand(long basecampId, long memberId, String message) {}
