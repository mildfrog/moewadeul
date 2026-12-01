package com.moewadeul.content.post.application;

public class CommunityPostFixture {

    private final CommunityPostCommandService commandService;

    CommunityPostFixture(CommunityPostCommandService commandService) {
        this.commandService = commandService;
    }

    public long write(long authorId) {
        return commandService.write(authorId, new CommunityPostWriteCommand("제목", "본문", null));
    }
}
