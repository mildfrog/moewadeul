package com.moewadeul.basecamp.query.application;

import com.moewadeul.basecamp.lifecycle.domain.BasecampRelation;
import com.moewadeul.basecamp.lifecycle.domain.BasecampStatus;

public record MyBasecampListQuery(BasecampRelation relation, BasecampStatus status, int page, int size) {}
