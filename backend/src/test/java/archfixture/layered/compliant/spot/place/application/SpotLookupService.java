package archfixture.layered.compliant.spot.place.application;

import archfixture.layered.compliant.common.module.ModuleApi;

@ModuleApi
public class SpotLookupService {

    public SpotSummary find(long id) {
        return new SpotSummary("야영지");
    }

    public record SpotSummary(String name) {}
}
