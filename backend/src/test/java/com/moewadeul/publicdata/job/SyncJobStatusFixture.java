package com.moewadeul.publicdata.job;

public final class SyncJobStatusFixture {

    private SyncJobStatusFixture() {}

    public static Class<? extends Enum<?>> type() {
        return SyncJobStatus.class;
    }
}
