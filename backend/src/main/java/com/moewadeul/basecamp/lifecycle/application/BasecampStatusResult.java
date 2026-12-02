package com.moewadeul.basecamp.lifecycle.application;

import com.moewadeul.basecamp.lifecycle.domain.BasecampStatus;

public record BasecampStatusResult(long basecampId, BasecampStatus status) {}
