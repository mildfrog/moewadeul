package com.moewadeul.basecamp.query;

import com.moewadeul.basecamp.lifecycle.BasecampRelation;
import com.moewadeul.basecamp.lifecycle.BasecampStatus;

public record MyBasecampListQuery(BasecampRelation relation, BasecampStatus status, int page, int size) {}
