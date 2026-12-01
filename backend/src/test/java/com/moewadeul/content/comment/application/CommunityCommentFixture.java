package com.moewadeul.content.comment.application;

public class CommunityCommentFixture {

    private final CommunityCommentCommandService commandService;

    CommunityCommentFixture(CommunityCommentCommandService commandService) {
        this.commandService = commandService;
    }

    public long write(long authorId, long postId) {
        return commandService.write(authorId, postId, new CommunityCommentWriteCommand("댓글", null));
    }

    public void revise(long authorId, long commentId, String content) {
        commandService.revise(authorId, commentId, content);
    }
}
