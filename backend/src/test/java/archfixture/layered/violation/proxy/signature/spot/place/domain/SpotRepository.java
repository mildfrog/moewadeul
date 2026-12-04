package archfixture.layered.violation.proxy.signature.spot.place.domain;

import org.springframework.data.repository.NoRepositoryBean;
import org.springframework.data.repository.Repository;

@NoRepositoryBean
public interface SpotRepository extends Repository<Spot, Long> {

    Spot[] findNear(double latitude, double longitude);
}
