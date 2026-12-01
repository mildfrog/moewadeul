package archfixture.c.violation.r9.jpa.spot.place;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.NoRepositoryBean;

@NoRepositoryBean
interface SpotJpaRepository extends JpaRepository<Object, Long> {}
