package archfixture.layered.violation.r7.bypass.spot.place.domain;

import org.springframework.scheduling.config.ScheduledTaskRegistrar;

class SpotTaskRegistrar {

    void configureTasks(ScheduledTaskRegistrar registrar) {
        registrar.addFixedDelayTask(() -> {}, 1000);
    }
}
