package archfixture.layered.violation.r0.roles.spot.place.domain;

import org.springframework.data.repository.NoRepositoryBean;
import org.springframework.data.repository.PagingAndSortingRepository;

@NoRepositoryBean
interface SpotPageRepository extends PagingAndSortingRepository<Object, Long> {}
