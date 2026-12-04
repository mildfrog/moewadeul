package archfixture.layered.compliant.spot.place.application;

import archfixture.layered.compliant.spot.place.domain.SpotRepository;
import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SpotService {

    private final SpotRepository repository;
    private final Clock clock;

    SpotService(SpotRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public String name(long id) {
        return repository.findById(id).orElseThrow().name();
    }

    Instant recalculate() {
        return Instant.now(clock);
    }
}
