package com.moewadeul.spot.bakji.infrastructure;

import com.moewadeul.spot.bakji.domain.BakjiDuplicateCondition;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface BakjiDuplicateMapper {

    List<BakjiDuplicateRow> selectDuplicates(@Param("dup") BakjiDuplicateCondition condition);
}
