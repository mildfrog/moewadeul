package com.moewadeul.publicdata.api;

import com.moewadeul.publicdata.domain.SyncJobType;
import jakarta.validation.constraints.NotNull;

record SyncJobLaunchRequest(@NotNull SyncJobType jobType) {}
