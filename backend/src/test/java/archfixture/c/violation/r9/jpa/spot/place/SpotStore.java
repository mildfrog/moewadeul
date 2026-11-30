package archfixture.c.violation.r9.jpa.spot.place;

import org.springframework.data.repository.NoRepositoryBean;
import org.springframework.data.repository.Repository;

@NoRepositoryBean
interface SpotStore extends Repository<Object, Long> {}
