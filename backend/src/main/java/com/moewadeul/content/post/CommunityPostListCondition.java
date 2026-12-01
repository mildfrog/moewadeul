package com.moewadeul.content.post;

record CommunityPostListCondition(
        Long spotId, Integer minLikeCount, String searchType, String keyword, Long minPostId, Long cursor) {}
