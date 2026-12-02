package archfixture.layered.violation.r14.common.common.storage;

import com.moewadeul.common.scheduling.ScheduledJobRunner;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;

class ImageScheduler {

    private final ScheduledJobRunner jobRunner;

    ImageScheduler(ScheduledJobRunner jobRunner) {
        this.jobRunner = jobRunner;
    }

    void configureTasks(ScheduledTaskRegistrar registrar) {
        registrar.addFixedDelayTask(() -> jobRunner.run("image", () -> {}), 1000);
    }
}
