package com.moewadeul.basecamp.membership;

import com.moewadeul.basecamp.lifecycle.BasecampApplicationStatus;

record BasecampRejectResult(long applicationId, BasecampApplicationStatus status) {}
