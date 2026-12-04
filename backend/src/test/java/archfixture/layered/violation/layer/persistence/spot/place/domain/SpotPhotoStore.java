package archfixture.layered.violation.layer.persistence.spot.place.domain;

import org.springframework.data.repository.NoRepositoryBean;
import org.springframework.data.repository.Repository;

@NoRepositoryBean
public interface SpotPhotoStore extends Repository<Object, Long> {}
