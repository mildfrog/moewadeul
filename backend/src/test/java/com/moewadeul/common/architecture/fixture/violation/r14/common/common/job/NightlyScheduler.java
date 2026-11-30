package com.moewadeul.common.architecture.fixture.violation.r14.common.common.job;

import com.moewadeul.common.scheduling.ScheduledJobRunner;
import org.springframework.scheduling.annotation.Scheduled;

public class NightlyScheduler {

    private final ScheduledJobRunner jobRunner;

    public NightlyScheduler(ScheduledJobRunner jobRunner) {
        this.jobRunner = jobRunner;
    }

    @Scheduled(fixedDelay = 1000)
    public void run() {
        jobRunner.run("nightly", () -> {});
    }
}
