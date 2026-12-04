package archfixture.layered.violation.scheduling.bypass.spot.place.domain;

import org.springframework.scheduling.config.ScheduledTaskRegistrar;

class SpotTaskRegistrar {

    void configureTasks(ScheduledTaskRegistrar registrar) {
        registrar.addFixedDelayTask(() -> {}, 1000);
    }
}
