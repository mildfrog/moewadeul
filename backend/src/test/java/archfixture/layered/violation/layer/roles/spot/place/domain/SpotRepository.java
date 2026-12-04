package archfixture.layered.violation.layer.roles.spot.place.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.NoRepositoryBean;

@NoRepositoryBean
interface SpotRepository extends JpaRepository<Object, Long> {}
