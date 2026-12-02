package archfixture.layered.violation.r7.bypass.spot.place.application;

import org.springframework.scheduling.annotation.Scheduled;

class SpotCleanupScheduler {

    @Scheduled(fixedDelay = 1000)
    void cleanUp() {}
}
