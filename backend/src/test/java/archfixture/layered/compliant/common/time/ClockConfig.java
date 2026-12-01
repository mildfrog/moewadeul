package archfixture.layered.compliant.common.time;

import java.time.Clock;

class ClockConfig {

    Clock clock() {
        return Clock.systemUTC();
    }
}
