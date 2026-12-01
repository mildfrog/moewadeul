package com.moewadeul.basecamp.membership.application;

import com.moewadeul.basecamp.lifecycle.domain.BasecampApplicationStatus;

public record BasecampRejectResult(long applicationId, BasecampApplicationStatus status) {}
