package com.moewadeul.content.post;

import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
interface CommunityPostMapper {

    List<CommunityPostRow> selectActive(
            @Param("condition") CommunityPostListCondition condition, @Param("limit") int limit);

    Long selectActiveIdAfter(@Param("offset") int offset);

    Optional<CommunityPostRow> selectActiveById(@Param("postId") long postId, @Param("viewerId") Long viewerId);

    int addViewCount(@Param("postId") long postId, @Param("views") long views);
}
