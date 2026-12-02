package archfixture.layered.violation.r13.now.spot.place.domain;

import java.time.Clock;

class SpotClockFactory {

    Clock clock() {
        return Clock.systemUTC();
    }
}
