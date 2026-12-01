package com.moewadeul.content.memory.application;

import java.time.LocalDate;
import java.util.List;

public class MemoryFixture {

    private final MemoryCommandService commandService;

    MemoryFixture(MemoryCommandService commandService) {
        this.commandService = commandService;
    }

    public long writePublic(long authorId) {
        return commandService.write(
                authorId,
                new MemoryWriteCommand(null, 37.25, 127.25, LocalDate.of(2026, 10, 4), 1, null, "PUBLIC", List.of()));
    }
}
