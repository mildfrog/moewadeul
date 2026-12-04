package archfixture.layered.violation.r9.jpa.spot.place.infrastructure;

import org.springframework.data.repository.NoRepositoryBean;
import org.springframework.data.repository.PagingAndSortingRepository;

@NoRepositoryBean
public interface SpotPageStore extends PagingAndSortingRepository<Object, Long> {}
