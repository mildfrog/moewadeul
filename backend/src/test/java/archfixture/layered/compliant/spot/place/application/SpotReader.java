package archfixture.layered.compliant.spot.place.application;

import archfixture.layered.compliant.spot.place.infrastructure.SpotMapper;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class SpotReader {

    private final SpotMapper mapper;

    SpotReader(SpotMapper mapper) {
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    List<SpotItem> readAll() {
        return mapper.selectAll().stream().map(SpotItem::from).toList();
    }
}
