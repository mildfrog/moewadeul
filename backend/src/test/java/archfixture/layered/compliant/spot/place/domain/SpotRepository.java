package archfixture.layered.compliant.spot.place.domain;

import java.util.Optional;
import org.springframework.data.repository.NoRepositoryBean;
import org.springframework.data.repository.Repository;

@NoRepositoryBean
public interface SpotRepository extends Repository<Spot, Long> {

    Optional<Spot> findById(Long id);
}
