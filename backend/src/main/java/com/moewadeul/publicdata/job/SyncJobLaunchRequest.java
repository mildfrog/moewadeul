package com.moewadeul.publicdata.job;

import jakarta.validation.constraints.NotNull;

record SyncJobLaunchRequest(@NotNull SyncJobType jobType) {}
