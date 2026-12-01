package archfixture.layered.compliant.spot.place.infrastructure;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface SpotStatsMapper {

    List<SpotStatsRow> selectStats(SpotStatsRow.Range range);
}
