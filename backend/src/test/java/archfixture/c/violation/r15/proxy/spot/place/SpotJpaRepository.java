package archfixture.c.violation.r15.proxy.spot.place;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.NoRepositoryBean;

@NoRepositoryBean
public interface SpotJpaRepository extends SpotRepository, JpaRepository<Spot, Long> {}
