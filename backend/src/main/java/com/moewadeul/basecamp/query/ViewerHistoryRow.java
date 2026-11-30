package com.moewadeul.basecamp.query;

import com.moewadeul.basecamp.lifecycle.BasecampApplicationStatus;
import com.moewadeul.basecamp.lifecycle.BasecampMemberStatus;

public record ViewerHistoryRow(
        long basecampId, BasecampMemberStatus memberStatus, BasecampApplicationStatus applicationStatus) {}
