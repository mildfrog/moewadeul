package archfixture.layered.violation.r15.proxy.spot.place.infrastructure;

import archfixture.layered.violation.r15.proxy.spot.place.domain.SpotRepository;
import org.springframework.data.repository.NoRepositoryBean;
import org.springframework.data.repository.Repository;

@NoRepositoryBean
public interface SpotJpaRepository extends SpotRepository, Repository<SpotSummaryRow, Long> {}
