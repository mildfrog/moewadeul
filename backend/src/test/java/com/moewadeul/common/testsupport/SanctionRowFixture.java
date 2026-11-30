package com.moewadeul.common.testsupport;

import static com.moewadeul.common.testsupport.RowInserts.insertReturningId;
import static com.moewadeul.common.testsupport.RowInserts.utc;

import java.time.Instant;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;

public class SanctionRowFixture {

    private static final String INSERT =
            "INSERT INTO sanction (member_id, type, level, report_id, reason, starts_at, ends_at, status, created_by,"
                    + " lifted_by, lifted_at, created_at, updated_at) VALUES (?, ?, ?, ?, ?,"
                    + " COALESCE(?, NOW(6)), ?, ?, ?, ?, ?, COALESCE(?, NOW(6)), COALESCE(?, NOW(6)))";

    private final JdbcTemplate jdbc;

    public SanctionRowFixture(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public static NewSanction aSanction(long memberId) {
        return new NewSanction(memberId);
    }

    public long insert(NewSanction sanction) {
        return insertReturningId(jdbc, INSERT, sanction.args());
    }

    public void insertAll(List<NewSanction> sanctions) {
        jdbc.batchUpdate(INSERT, sanctions.stream().map(NewSanction::args).toList());
    }

    public static final class NewSanction {

        private final long memberId;
        private String type = "WARNING";
        private Integer level;
        private Long reportId;
        private String reason = "테스트";
        private Instant startsAt;
        private Instant endsAt;
        private String status = "ACTIVE";
        private Long createdBy;
        private Long liftedBy;
        private Instant liftedAt;
        private Instant createdAt;

        private NewSanction(long memberId) {
            this.memberId = memberId;
        }

        public NewSanction type(String type) {
            this.type = type;
            return this;
        }

        public NewSanction level(Integer level) {
            this.level = level;
            return this;
        }

        public NewSanction reportId(Long reportId) {
            this.reportId = reportId;
            return this;
        }

        public NewSanction reason(String reason) {
            this.reason = reason;
            return this;
        }

        public NewSanction startsAt(Instant startsAt) {
            this.startsAt = startsAt;
            return this;
        }

        public NewSanction endsAt(Instant endsAt) {
            this.endsAt = endsAt;
            return this;
        }

        public NewSanction status(String status) {
            this.status = status;
            return this;
        }

        public NewSanction createdBy(Long createdBy) {
            this.createdBy = createdBy;
            return this;
        }

        public NewSanction liftedBy(Long liftedBy) {
            this.liftedBy = liftedBy;
            return this;
        }

        public NewSanction liftedAt(Instant liftedAt) {
            this.liftedAt = liftedAt;
            return this;
        }

        public NewSanction createdAt(Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        private Object[] args() {
            return new Object[] {
                memberId,
                type,
                level,
                reportId,
                reason,
                utc(startsAt),
                utc(endsAt),
                status,
                createdBy,
                liftedBy,
                utc(liftedAt),
                utc(createdAt),
                utc(createdAt)
            };
        }
    }
}
