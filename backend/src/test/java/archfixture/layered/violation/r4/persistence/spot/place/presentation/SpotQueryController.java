package archfixture.layered.violation.r4.persistence.spot.place.presentation;

import archfixture.layered.violation.r4.persistence.spot.place.domain.SpotRepository;
import org.springframework.web.bind.annotation.RequestMapping;

@RequestMapping("/api/spots")
class SpotQueryController {

    SpotQueryController(SpotRepository repository) {}
}
