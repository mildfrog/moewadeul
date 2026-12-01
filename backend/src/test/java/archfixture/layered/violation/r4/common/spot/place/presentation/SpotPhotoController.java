package archfixture.layered.violation.r4.common.spot.place.presentation;

import archfixture.layered.violation.r4.common.spot.place.infrastructure.SpotPhotoStore;
import org.springframework.web.bind.annotation.RestController;

@RestController
class SpotPhotoController {

    SpotPhotoController(SpotPhotoStore store) {}
}
