package archfixture.c.compliant.review.application;

import archfixture.c.compliant.spot.place.SpotLookupService;

public class ReviewService {

    private final SpotLookupService spots;

    public ReviewService(SpotLookupService spots) {
        this.spots = spots;
    }

    public String spotName(long id) {
        SpotLookupService.SpotSummary summary = spots.find(id);
        return summary.name();
    }
}
