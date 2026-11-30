package archfixture.c.violation.r5.misplaced.spot.place;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.RestController;

@RestController
class SpotController {

    @Transactional
    void show() {}
}
