package archfixture.c.compliant.spot.place;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.NoRepositoryBean;

@NoRepositoryBean
interface SpotJpaRepository extends SpotRepository, JpaRepository<Spot, Long> {}
