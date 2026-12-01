package archfixture.layered.compliant.spot.place.infrastructure;

import archfixture.layered.compliant.spot.place.domain.Spot;
import archfixture.layered.compliant.spot.place.domain.SpotRepository;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.NoRepositoryBean;

@NoRepositoryBean
interface SpotJpaRepository extends SpotRepository, JpaRepository<Spot, Long> {}
