package archfixture.layered.violation.clock.now.spot.place.domain;

import java.time.Clock;

class SpotClockFactory {

    Clock clock() {
        return Clock.systemUTC();
    }
}
