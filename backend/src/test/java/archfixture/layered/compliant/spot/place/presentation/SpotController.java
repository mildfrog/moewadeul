package archfixture.layered.compliant.spot.place.presentation;

import archfixture.layered.compliant.spot.place.application.SpotService;
import org.springframework.web.bind.annotation.RestController;

@RestController
class SpotController {

    private final SpotService service;

    SpotController(SpotService service) {
        this.service = service;
    }

    SpotResponse show(long id) {
        return new SpotResponse(service.name(id));
    }
}
