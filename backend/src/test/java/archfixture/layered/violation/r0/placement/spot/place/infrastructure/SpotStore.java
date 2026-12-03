package archfixture.layered.violation.r0.placement.spot.place.infrastructure;

import org.springframework.data.repository.NoRepositoryBean;
import org.springframework.data.repository.Repository;

@NoRepositoryBean
interface SpotStore extends Repository<Object, Long> {}
