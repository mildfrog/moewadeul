package com.moewadeul.program.enrollment;

import static org.assertj.core.api.Assertions.assertThat;

import com.moewadeul.common.testsupport.IntegrationTest;
import com.moewadeul.common.testsupport.MemberRepositoryFixture;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

@IntegrationTest
class ProgramVacancyAlertIndexIntegrationTest {

    private static final String LOCK_ALERT_TARGETS_SQL = """
            SELECT v.member_id FROM program_vacancy_alert v
            WHERE v.program_id = ?
              AND NOT EXISTS (
                  SELECT 1 FROM program_application a
                  WHERE a.program_id = v.program_id
                    AND a.member_id = v.member_id
                    AND a.status IN ('PENDING_PAYMENT', 'CONFIRMED'))
              AND (v.notified_at IS NULL OR v.notified_at <= ?)
            ORDER BY v.id
            FOR UPDATE
            """;

    private static final int PROGRAMS = 20;
    private static final int ALERTS_PER_PROGRAM = 50;

    @Autowired
    private MemberRepositoryFixture memberRepository;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    @DisplayName("[F-20][PG-07] 알림 대상 잠금 읽기는 행사별 알림이 여럿 쌓여 있어도 (program_id, member_id) 유니크 인덱스로 그 행사의 행만 찾는다")
    void lockAlertTargetsUsesProgramMemberUniqueIndex() {
        // given
        ProgramApplyFixture fixture = new ProgramApplyFixture(jdbc, memberRepository);
        List<Long> members = fixture.saveEmailVerifiedMembers(ALERTS_PER_PROGRAM);
        long firstMember = members.getFirst();
        long lastMember = members.getLast();
        long targetProgramId = 0;
        for (int i = 0; i < PROGRAMS; i++) {
            long programId = fixture.saveProgram(1, false);
            jdbc.update(
                    "INSERT INTO program_vacancy_alert (program_id, member_id, created_at)"
                            + " SELECT ?, id, NOW(6) FROM member WHERE id BETWEEN ? AND ? AND email LIKE 'bulk-%'",
                    programId, firstMember, lastMember);
            if (i == PROGRAMS / 2) {
                targetProgramId = programId;
            }
        }
        jdbc.execute("ANALYZE TABLE program_vacancy_alert");

        // when
        List<Map<String, Object>> plan = jdbc.queryForList(
                "EXPLAIN " + LOCK_ALERT_TARGETS_SQL, targetProgramId, LocalDateTime.of(2026, 10, 5, 3, 0));

        // then
        assertThat(plan)
                .filteredOn(row -> "v".equals(row.get("table")))
                .singleElement()
                .satisfies(row -> assertThat(row.get("key")).isEqualTo("uk_program_vacancy_alert_program_member"));
    }
}
