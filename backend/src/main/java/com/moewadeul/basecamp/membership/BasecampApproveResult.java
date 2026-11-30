package com.moewadeul.basecamp.membership;

import com.moewadeul.basecamp.lifecycle.BasecampStatus;

public record BasecampApproveResult(int headcount, BasecampStatus status) {}
