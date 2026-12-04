package archfixture.layered.violation.repository.open.spot.place.infrastructure;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.NoRepositoryBean;

@NoRepositoryBean
public interface SpotJpaRepository extends JpaRepository<Object, Long> {}
