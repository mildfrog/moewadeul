package archfixture.layered.violation.layer.adapter.spot.place.presentation;

import archfixture.layered.violation.layer.adapter.common.storage.ImageStorage;
import org.springframework.web.bind.annotation.RestController;

@RestController
class SpotController {

    SpotController(ImageStorage storage) {}
}
