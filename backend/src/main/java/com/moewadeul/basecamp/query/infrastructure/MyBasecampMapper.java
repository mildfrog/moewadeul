package com.moewadeul.basecamp.query.infrastructure;

import com.moewadeul.basecamp.lifecycle.domain.BasecampRelation;
import com.moewadeul.basecamp.lifecycle.domain.BasecampStatus;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface MyBasecampMapper {

    List<MyBasecampRow> selectMine(
            @Param("memberId") long memberId,
            @Param("relation") BasecampRelation relation,
            @Param("status") BasecampStatus status,
            @Param("offset") long offset,
            @Param("limit") int limit);
}
