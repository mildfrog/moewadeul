package com.moewadeul.basecamp.membership;

import com.moewadeul.basecamp.lifecycle.BasecampApplicationStatus;

public record BasecampApplyResult(long applicationId, BasecampApplicationStatus status) {}
