package com.moewadeul.basecamp.lifecycle;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface BasecampScheduleMapper {

    List<BasecampSchedule> selectInProgressSchedules(@Param("viewerId") long viewerId);
}
