package com.moewadeul.common.testsupport;

import org.springframework.jdbc.core.JdbcTemplate;

public class MemoryLikeRowFixture {

    private static final String INSERT =
            "INSERT INTO memory_like (memory_id, member_id, created_at) VALUES (?, ?, NOW(6))";

    private final JdbcTemplate jdbc;

    public MemoryLikeRowFixture(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void insert(long memoryId, long memberId) {
        jdbc.update(INSERT, memoryId, memberId);
    }
}
