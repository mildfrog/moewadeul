package archfixture.c.violation.r7.bypass.spot.place;

import org.springframework.scheduling.annotation.Scheduled;

class SpotCleanupScheduler {

    @Scheduled(fixedDelay = 1000)
    void cleanUp() {}
}
