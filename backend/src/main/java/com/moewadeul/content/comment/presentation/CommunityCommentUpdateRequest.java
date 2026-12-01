package com.moewadeul.content.comment.presentation;

import com.moewadeul.content.comment.domain.CommunityComment;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

record CommunityCommentUpdateRequest(
        @NotBlank(message = "댓글을 입력해 주세요.")
        @Size(max = CommunityComment.CONTENT_MAX_LENGTH, message = "댓글은 1000자 이하여야 해요.")
        String content) {}
