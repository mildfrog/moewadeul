package archfixture.layered.violation.scheduling.bypass.spot.place.application;

import org.springframework.scheduling.annotation.Scheduled;

class SpotCleanupScheduler {

    @Scheduled(fixedDelay = 1000)
    void cleanUp() {}
}
