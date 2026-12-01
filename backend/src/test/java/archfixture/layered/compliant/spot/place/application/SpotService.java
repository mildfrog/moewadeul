package archfixture.layered.compliant.spot.place.application;

import archfixture.layered.compliant.spot.place.domain.SpotRepository;
import com.moewadeul.common.transaction.OutsideTransaction;
import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SpotService {

    private final SpotRepository repository;
    private final SpotApplier applier;
    private final Clock clock;

    SpotService(SpotRepository repository, SpotApplier applier, Clock clock) {
        this.repository = repository;
        this.applier = applier;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public String name(long id) {
        return repository.find(id).name();
    }

    Instant recalculate() {
        OutsideTransaction.require("장소마다 따로 커밋해야 한다.");
        applier.apply();
        return Instant.now(clock);
    }
}
