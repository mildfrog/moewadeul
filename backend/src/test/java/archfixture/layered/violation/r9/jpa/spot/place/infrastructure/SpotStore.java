package archfixture.layered.violation.r9.jpa.spot.place.infrastructure;

import org.springframework.data.repository.NoRepositoryBean;
import org.springframework.data.repository.Repository;

@NoRepositoryBean
public interface SpotStore extends Repository<Object, Long> {}
