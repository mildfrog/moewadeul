package archfixture.c.violation.r4.persistence.spot.place;

import org.springframework.web.bind.annotation.RequestMapping;

@RequestMapping("/api/spots")
class SpotQueryController {

    SpotQueryController(SpotRepository repository) {}
}
