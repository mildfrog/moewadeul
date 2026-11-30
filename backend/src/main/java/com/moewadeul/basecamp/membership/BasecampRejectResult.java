package com.moewadeul.basecamp.membership;

import com.moewadeul.basecamp.lifecycle.BasecampApplicationStatus;

public record BasecampRejectResult(long applicationId, BasecampApplicationStatus status) {}
