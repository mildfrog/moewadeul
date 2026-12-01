package com.moewadeul.basecamp.query.infrastructure;

import com.moewadeul.basecamp.lifecycle.domain.BasecampApplicationStatus;
import com.moewadeul.basecamp.lifecycle.domain.BasecampMemberStatus;

public record ViewerHistoryRow(
        long basecampId, BasecampMemberStatus memberStatus, BasecampApplicationStatus applicationStatus) {}
