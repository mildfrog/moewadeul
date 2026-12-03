package archfixture.layered.violation.r9.jpa.spot.place.domain;

import org.springframework.data.repository.NoRepositoryBean;
import org.springframework.data.repository.Repository;

@NoRepositoryBean
public interface SpotRepository extends Repository<Object, Long> {}
