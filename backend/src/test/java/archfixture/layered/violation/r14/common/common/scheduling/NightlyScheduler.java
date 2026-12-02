package archfixture.layered.violation.r14.common.common.scheduling;

import com.moewadeul.common.scheduling.ScheduledJobRunner;
import org.springframework.scheduling.annotation.Scheduled;

class NightlyScheduler {

    private final ScheduledJobRunner jobRunner;

    NightlyScheduler(ScheduledJobRunner jobRunner) {
        this.jobRunner = jobRunner;
    }

    @Scheduled(fixedDelay = 1000)
    void run() {
        jobRunner.run("nightly", () -> {});
    }
}
