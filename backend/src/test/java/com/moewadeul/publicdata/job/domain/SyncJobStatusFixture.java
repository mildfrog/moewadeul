package com.moewadeul.publicdata.job.domain;

public final class SyncJobStatusFixture {

    private SyncJobStatusFixture() {}

    public static Class<? extends Enum<?>> type() {
        return SyncJobStatus.class;
    }
}
