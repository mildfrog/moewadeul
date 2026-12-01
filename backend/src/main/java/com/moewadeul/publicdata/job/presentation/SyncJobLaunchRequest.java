package com.moewadeul.publicdata.job.presentation;

import com.moewadeul.publicdata.job.domain.SyncJobType;
import jakarta.validation.constraints.NotNull;

record SyncJobLaunchRequest(@NotNull SyncJobType jobType) {}
