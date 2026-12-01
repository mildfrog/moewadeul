package com.moewadeul.basecamp.lifecycle.infrastructure;

import java.time.Instant;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface BasecampContactCleanupMapper {

    List<Long> selectClearableIds(@Param("completedBefore") Instant completedBefore, @Param("limit") int limit);

    int clearContactInfo(
            @Param("ids") List<Long> ids, @Param("completedBefore") Instant completedBefore, @Param("now") Instant now);
}
