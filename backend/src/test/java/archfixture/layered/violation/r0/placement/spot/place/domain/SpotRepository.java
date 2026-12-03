package archfixture.layered.violation.r0.placement.spot.place.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.NoRepositoryBean;

@NoRepositoryBean
interface SpotRepository extends JpaRepository<Object, Long> {}
