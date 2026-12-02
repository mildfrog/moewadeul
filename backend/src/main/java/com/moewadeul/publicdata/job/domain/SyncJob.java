package com.moewadeul.publicdata.job.domain;

import java.time.Duration;

public interface SyncJob<R> {

    SyncJobType type();

    Duration staleAfter();

    R run(SyncJobStart start);
}
