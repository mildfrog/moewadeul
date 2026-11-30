package archfixture.c.violation.r5.misplaced.spot.place;

import org.springframework.transaction.annotation.Transactional;

class SpotClient {

    @Transactional
    void call() {}
}
