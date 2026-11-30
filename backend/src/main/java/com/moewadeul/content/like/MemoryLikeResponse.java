package com.moewadeul.content.like;

record MemoryLikeResponse(boolean liked, long likeCount) {

    static MemoryLikeResponse from(MemoryLikeResult result) {
        return new MemoryLikeResponse(result.liked(), result.likeCount());
    }
}
