package com.moewadeul.basecamp.lifecycle.application;

import com.moewadeul.basecamp.lifecycle.domain.BasecampStatus;

public record BasecampOpenResult(long basecampId, BasecampStatus status) {}
