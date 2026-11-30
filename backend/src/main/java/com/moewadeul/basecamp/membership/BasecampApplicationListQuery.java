package com.moewadeul.basecamp.membership;

import com.moewadeul.basecamp.lifecycle.BasecampApplicationStatus;

public record BasecampApplicationListQuery(BasecampApplicationStatus status, int page, int size) {}
