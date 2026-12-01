package com.moewadeul.content.comment.application;

public record CommunityCommentWriteCommand(String content, Long parentId) {}
