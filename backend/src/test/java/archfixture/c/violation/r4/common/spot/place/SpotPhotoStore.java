package archfixture.c.violation.r4.common.spot.place;

import org.springframework.data.repository.NoRepositoryBean;
import org.springframework.data.repository.Repository;

@NoRepositoryBean
interface SpotPhotoStore extends Repository<Object, Long> {}
