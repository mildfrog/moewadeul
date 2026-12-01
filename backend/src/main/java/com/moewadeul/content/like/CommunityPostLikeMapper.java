package com.moewadeul.content.like;

import com.moewadeul.content.post.CommunityPostStatus;
import java.time.Instant;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
interface CommunityPostLikeMapper {

    void insertIgnoringDuplicate(
            @Param("postId") long postId, @Param("memberId") long memberId, @Param("now") Instant now);

    void delete(@Param("postId") long postId, @Param("memberId") long memberId);

    CommunityPostStatus lockPostStatus(@Param("postId") long postId);

    void refreshLikeCount(@Param("postId") long postId);

    long selectLikeCount(@Param("postId") long postId);
}
