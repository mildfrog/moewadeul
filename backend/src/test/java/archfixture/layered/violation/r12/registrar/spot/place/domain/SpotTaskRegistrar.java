package archfixture.layered.violation.r12.registrar.spot.place.domain;

import org.springframework.scheduling.config.ScheduledTaskRegistrar;

class SpotTaskRegistrar {

    void configureTasks(ScheduledTaskRegistrar registrar) {
        registrar.addFixedDelayTask(() -> {}, 1000);
    }
}
