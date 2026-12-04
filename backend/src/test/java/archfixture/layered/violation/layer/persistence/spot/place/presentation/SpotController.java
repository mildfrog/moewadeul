package archfixture.layered.violation.layer.persistence.spot.place.presentation;

import archfixture.layered.violation.layer.persistence.spot.place.infrastructure.SpotJpaRepository;
import org.springframework.web.bind.annotation.RestController;

@RestController
class SpotController {

    SpotController(SpotJpaRepository repository) {}
}
