package archfixture.layered.violation.r4.common.spot.place.infrastructure;

import org.springframework.data.repository.NoRepositoryBean;
import org.springframework.data.repository.Repository;

@NoRepositoryBean
public interface SpotPhotoStore extends Repository<Object, Long> {}
