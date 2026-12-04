package archfixture.layered.violation.scheduling.bypass.spot.place.domain;

import com.moewadeul.common.scheduling.ScheduledJobRunner;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;

class SpotRegisterOnlyRegistrar {

    private final ScheduledJobRunner jobRunner;

    SpotRegisterOnlyRegistrar(ScheduledJobRunner jobRunner) {
        this.jobRunner = jobRunner;
    }

    void configureTasks(ScheduledTaskRegistrar registrar) {
        jobRunner.register("spot-cleanup");
        registrar.addCronTask(() -> {}, "0 0 5 * * *");
    }
}
