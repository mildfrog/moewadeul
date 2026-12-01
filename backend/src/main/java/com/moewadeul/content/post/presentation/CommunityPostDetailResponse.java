package com.moewadeul.content.post.presentation;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.moewadeul.content.post.application.CommunityPostItem;
import com.moewadeul.content.post.presentation.CommunityPostItemResponse.Author;
import com.moewadeul.content.post.presentation.CommunityPostItemResponse.LinkedSpot;
import java.time.Instant;
import java.util.List;

record CommunityPostDetailResponse(
        long postId,
        String title,
        String content,
        List<Image> images,
        Author author,
        @JsonInclude(JsonInclude.Include.NON_NULL) LinkedSpot spot,
        long likeCount,
        long commentCount,
        long viewCount,
        Instant createdAt,
        Instant updatedAt,
        @JsonInclude(JsonInclude.Include.NON_NULL) Boolean likedByMe) {

    public record Image(long imageId, String url) {}

    static CommunityPostDetailResponse from(CommunityPostItem item) {
        return new CommunityPostDetailResponse(
                item.postId(),
                item.title(),
                item.text(),
                item.images().stream()
                        .map(image -> new Image(image.imageId(), image.url()))
                        .toList(),
                new Author(item.authorId(), item.authorNickname()),
                LinkedSpot.of(item),
                item.likeCount(),
                item.commentCount(),
                item.viewCount(),
                item.createdAt(),
                item.updatedAt(),
                item.likedByMe());
    }
}
