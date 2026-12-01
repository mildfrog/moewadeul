package archfixture.layered.compliant.trip.solo.application;

import archfixture.layered.compliant.spot.place.application.SpotLookupService;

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
