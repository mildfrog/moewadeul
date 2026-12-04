package archfixture.layered.compliant.spot.place.application;

public class SpotLookupService {

    public SpotSummary find(long id) {
        return new SpotSummary("야영지");
    }

    public record SpotSummary(String name) {}
}
