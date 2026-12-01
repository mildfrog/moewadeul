package archfixture.c.compliant.spot.place;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;

@Mapper
interface SpotMapper extends SpotLockMapper {

    List<SpotRow> selectAll();
}
