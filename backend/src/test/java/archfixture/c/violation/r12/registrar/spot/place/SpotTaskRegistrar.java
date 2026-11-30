package archfixture.c.violation.r12.registrar.spot.place;

import org.springframework.scheduling.config.ScheduledTaskRegistrar;

class SpotTaskRegistrar {

    void configureTasks(ScheduledTaskRegistrar registrar) {
        registrar.addFixedDelayTask(() -> {}, 1000);
    }
}
