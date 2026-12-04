package archfixture.layered.violation.scheduling.bypass.spot.place.application;

import com.moewadeul.common.scheduling.ScheduledJobRunner;
import org.springframework.scheduling.annotation.Scheduled;

class SpotRegisterOnlyScheduler {

    private final ScheduledJobRunner jobRunner;

    SpotRegisterOnlyScheduler(ScheduledJobRunner jobRunner) {
        this.jobRunner = jobRunner;
    }

    @Scheduled(fixedDelay = 1000)
    void cleanUp() {
        jobRunner.register("spot-cleanup");
    }
}
