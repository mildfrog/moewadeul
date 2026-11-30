package com.moewadeul.basecamp.membership;

record BasecampApplyCommand(long basecampId, long memberId, String message) {}
