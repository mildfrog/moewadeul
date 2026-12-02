package com.moewadeul.basecamp.membership.application;

import com.moewadeul.basecamp.lifecycle.domain.BasecampApplicationStatus;

public record BasecampApplicationListQuery(BasecampApplicationStatus status, int page, int size) {}
