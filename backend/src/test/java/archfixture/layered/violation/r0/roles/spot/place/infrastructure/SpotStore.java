package archfixture.layered.violation.r0.roles.spot.place.infrastructure;

import org.springframework.data.repository.NoRepositoryBean;
import org.springframework.data.repository.Repository;

@NoRepositoryBean
interface SpotStore extends Repository<Object, Long> {}
