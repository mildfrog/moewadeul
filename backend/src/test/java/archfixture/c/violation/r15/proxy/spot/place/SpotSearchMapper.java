package archfixture.c.violation.r15.proxy.spot.place;

import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface SpotSearchMapper {

    SpotSummaryRow selectSummary(long id);

    List<SpotCellRow> selectCells(SpotArea area);

    Optional<SpotSummaryRow.Badge> selectBadge(long id);

    <L extends SpotLock> L selectLock(long id);

    void lockOrThrow(long id) throws SpotLockedException;

    long countAll();

    <T extends Comparable<T>> T maxOf(T value);

    static long cellOf(SpotCellRow row) {
        return row.cell();
    }

    private long lockId(SpotLock lock) {
        return lock.id();
    }
}
