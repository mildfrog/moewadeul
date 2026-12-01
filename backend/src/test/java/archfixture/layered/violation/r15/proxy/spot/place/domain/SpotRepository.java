package archfixture.layered.violation.r15.proxy.spot.place.domain;

public interface SpotRepository {

    Spot[] findNear(double latitude, double longitude);
}
