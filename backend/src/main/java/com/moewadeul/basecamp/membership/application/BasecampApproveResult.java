package com.moewadeul.basecamp.membership.application;

import com.moewadeul.basecamp.lifecycle.domain.BasecampStatus;

public record BasecampApproveResult(int headcount, BasecampStatus status) {}
