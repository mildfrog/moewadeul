package com.moewadeul.content.post.infrastructure;

import com.moewadeul.content.post.domain.CommunityPostListCondition;
import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface CommunityPostMapper {

    List<CommunityPostRow> selectActive(
            @Param("condition") CommunityPostListCondition condition, @Param("limit") int limit);

    Long selectActiveIdAfter(@Param("offset") int offset);

    Optional<CommunityPostRow> selectActiveById(@Param("postId") long postId, @Param("viewerId") Long viewerId);

    int addViewCount(@Param("postId") long postId, @Param("views") long views);
}
