package archfixture.c.violation.r15.proxy.spot.place;

interface SpotRepository {

    Spot[] findNear(double latitude, double longitude);
}
