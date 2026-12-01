package com.moewadeul.basecamp.membership.application;

import com.moewadeul.basecamp.lifecycle.domain.BasecampApplicationStatus;

public record BasecampApplyResult(long applicationId, BasecampApplicationStatus status) {}
