package com.moewadeul.common.architecture.fixture.violation.r14.common.common.image.application;

import com.moewadeul.common.scheduling.ScheduledJobRunner;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;

public class ImageScheduler {

    private final ScheduledJobRunner jobRunner;

    public ImageScheduler(ScheduledJobRunner jobRunner) {
        this.jobRunner = jobRunner;
    }

    public void configureTasks(ScheduledTaskRegistrar registrar) {
        registrar.addFixedDelayTask(() -> jobRunner.run("image", () -> {}), 1000);
    }
}
