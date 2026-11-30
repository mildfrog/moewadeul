package archfixture.c.violation.r13.now.spot.place;

import java.time.Clock;

class SpotClockFactory {

    Clock clock() {
        return Clock.systemUTC();
    }
}
