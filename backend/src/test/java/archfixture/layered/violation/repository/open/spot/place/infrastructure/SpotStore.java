package archfixture.layered.violation.repository.open.spot.place.infrastructure;

import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.NoRepositoryBean;

@NoRepositoryBean
public interface SpotStore extends CrudRepository<Object, Long> {}
