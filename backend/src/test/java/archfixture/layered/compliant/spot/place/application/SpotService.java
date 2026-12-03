package archfixture.layered.compliant.spot.place.application;

import archfixture.layered.compliant.spot.place.domain.SpotRepository;
import com.moewadeul.common.transaction.OutsideTransaction;
import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class SpotService {

    private final SpotRepository repository;
    private final TransactionTemplate transaction;
    private final Clock clock;

    SpotService(SpotRepository repository, TransactionTemplate transaction, Clock clock) {
        this.repository = repository;
        this.transaction = transaction;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public String name(long id) {
        return repository.findById(id).orElseThrow().name();
    }

    Instant recalculate() {
        OutsideTransaction.require("장소마다 따로 커밋해야 한다.");
        transaction.executeWithoutResult(status -> repository.findById(1L));
        return Instant.now(clock);
    }
}
