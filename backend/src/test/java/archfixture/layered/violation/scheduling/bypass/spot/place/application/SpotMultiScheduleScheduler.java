package archfixture.layered.violation.scheduling.bypass.spot.place.application;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.annotation.Schedules;

class SpotMultiScheduleScheduler {

    @Schedules({@Scheduled(fixedDelay = 1000), @Scheduled(cron = "0 0 5 * * *")})
    void cleanUp() {}
}
