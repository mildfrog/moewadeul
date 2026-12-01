package com.moewadeul.spot.publicspot.infrastructure;

import java.time.Instant;
import java.util.Collection;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface PublicSpotRemovalMapper {

    int clearSourceRemoved(@Param("spotIds") Collection<Long> spotIds, @Param("now") Instant now);

    int markSourceRemovedIfAbsent(@Param("spotIds") Collection<Long> spotIds, @Param("now") Instant now);
}
