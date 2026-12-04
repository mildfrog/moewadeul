package archfixture.layered.violation.proxy.signature.spot.place.infrastructure;

import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface SpotSearchMapper extends SpotLockPort {

    SpotSummaryRow selectSummary(long id);

    List<SpotCellRow> selectCells(SpotAreaRow area);

    Optional<SpotSummaryRow.Badge> selectBadge(long id);

    <L extends SpotLockRow> L selectLock(long id);

    void lockOrThrow(long id) throws SpotLockRow.Locked;

    long countAll();

    <T extends Comparable<T>> T maxOf(T value);

    static long cellOf(SpotCellRow row) {
        return row.cell();
    }

    private long lockId(SpotLockRow lock) {
        return lock.id();
    }
}
