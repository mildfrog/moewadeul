package archfixture.c.compliant.spot.place;

import archfixture.c.compliant.common.module.ModuleApi;

@ModuleApi
public class SpotLookupService {

    public SpotSummary find(long id) {
        return new SpotSummary("야영지");
    }

    public record SpotSummary(String name) {}
}
