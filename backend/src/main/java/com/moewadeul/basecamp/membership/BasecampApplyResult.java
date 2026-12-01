package com.moewadeul.basecamp.membership;

import com.moewadeul.basecamp.lifecycle.BasecampApplicationStatus;

record BasecampApplyResult(long applicationId, BasecampApplicationStatus status) {}
