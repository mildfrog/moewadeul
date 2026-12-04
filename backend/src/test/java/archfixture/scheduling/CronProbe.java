package archfixture.scheduling;

import com.moewadeul.common.time.KoreaTime;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.annotation.Schedules;

public class CronProbe {

    @Scheduled(cron = "0 0 4 * * *", zone = KoreaTime.ZONE_ID)
    void withoutPlaceholder() {}

    @Scheduled(cron = "${probe.utc.cron:0 0 4 * * *}")
    void withoutZone() {}

    @Scheduled(cron = "${moewadeul.program.payment-expiry.cron:0 */5 * * * *}", zone = KoreaTime.ZONE_ID)
    void changedFixedExpression() {}

    @Scheduled(cron = "${probe.invalid.cron:0 0 25 * * *}", zone = KoreaTime.ZONE_ID)
    void invalidExpression() {}

    @Scheduled(cron = "${probe.irregular.cron:0 0 1,5 * * *}", zone = KoreaTime.ZONE_ID)
    void irregularInterval() {}

    @Scheduled(cron = "${probe.weekly.cron:0 0 3 * * MON}", zone = KoreaTime.ZONE_ID)
    void weekly() {}

    @Schedules({
        @Scheduled(cron = "${probe.first.cron:0 0 1 * * *}", zone = KoreaTime.ZONE_ID),
        @Scheduled(cron = "${probe.second.cron:0 0 2 * * *}", zone = KoreaTime.ZONE_ID)
    })
    void twice() {}
}
