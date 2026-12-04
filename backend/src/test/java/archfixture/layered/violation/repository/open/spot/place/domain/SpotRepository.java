package archfixture.layered.violation.repository.open.spot.place.domain;

import org.springframework.data.repository.NoRepositoryBean;
import org.springframework.data.repository.Repository;

@NoRepositoryBean
public interface SpotRepository extends Repository<Object, Long> {}
