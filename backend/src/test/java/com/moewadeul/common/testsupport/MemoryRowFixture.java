package com.moewadeul.common.testsupport;

import static com.moewadeul.common.testsupport.RowInserts.insertReturningId;
import static com.moewadeul.common.testsupport.RowInserts.utc;

import java.time.Instant;
import java.time.LocalDate;
import org.springframework.jdbc.core.JdbcTemplate;

public class MemoryRowFixture {

    private static final String INSERT =
            "INSERT INTO memory (member_id, latitude, longitude, visited_date, nights, content, visibility, status,"
                    + " created_at, updated_at) VALUES (?, 37.56789, 127.12345, ?, 1, ?, ?, ?,"
                    + " COALESCE(?, NOW(6)), COALESCE(?, NOW(6)))";

    private final JdbcTemplate jdbc;

    public MemoryRowFixture(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public static NewMemory aMemoryRow(long memberId) {
        return new NewMemory(memberId);
    }

    public long insert(NewMemory memory) {
        return insertReturningId(jdbc, INSERT, new Object[] {
            memory.memberId,
            memory.visitedDate,
            memory.content,
            memory.visibility,
            memory.status,
            utc(memory.createdAt),
            utc(memory.updatedAt)
        });
    }

    public static final class NewMemory {

        private final long memberId;
        private LocalDate visitedDate = LocalDate.of(2026, 9, 30);
        private String content = "기록";
        private String visibility = "PRIVATE";
        private String status = "ACTIVE";
        private Instant createdAt;
        private Instant updatedAt;

        private NewMemory(long memberId) {
            this.memberId = memberId;
        }

        public NewMemory content(String content) {
            this.content = content;
            return this;
        }

        public NewMemory visibility(String visibility) {
            this.visibility = visibility;
            return this;
        }

        public NewMemory status(String status) {
            this.status = status;
            return this;
        }

        public NewMemory createdAt(Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public NewMemory updatedAt(Instant updatedAt) {
            this.updatedAt = updatedAt;
            return this;
        }
    }
}
