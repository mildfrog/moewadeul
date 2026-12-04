package archfixture.layered.violation.repository.open.spot.place.infrastructure;

import org.springframework.data.repository.NoRepositoryBean;
import org.springframework.data.repository.PagingAndSortingRepository;

@NoRepositoryBean
public interface SpotPageStore extends PagingAndSortingRepository<Object, Long> {}
