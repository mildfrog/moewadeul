package archfixture.layered.violation.r14.common.spot.place.application;

import com.moewadeul.common.scheduling.ScheduledJobRunner;
import org.springframework.scheduling.annotation.Scheduled;

class SpotCleanupScheduler {

    private final ScheduledJobRunner jobRunner;

    SpotCleanupScheduler(ScheduledJobRunner jobRunner) {
        this.jobRunner = jobRunner;
    }

    @Scheduled(fixedDelay = 1000)
    void cleanUp() {
        jobRunner.run("spot-cleanup", () -> {});
    }
}
