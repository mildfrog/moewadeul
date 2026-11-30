package com.moewadeul.basecamp.query;

import com.moewadeul.basecamp.lifecycle.BasecampRelation;
import com.moewadeul.basecamp.lifecycle.BasecampStatus;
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
