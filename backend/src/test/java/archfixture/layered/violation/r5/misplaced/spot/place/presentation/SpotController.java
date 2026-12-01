package archfixture.layered.violation.r5.misplaced.spot.place.presentation;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.RestController;

@RestController
class SpotController {

    @Transactional
    void show() {}
}
