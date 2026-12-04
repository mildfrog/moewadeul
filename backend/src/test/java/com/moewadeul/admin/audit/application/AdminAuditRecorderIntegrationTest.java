package com.moewadeul.admin.audit.application;

import static com.moewadeul.member.account.domain.MemberBuilder.aMember;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.moewadeul.admin.audit.domain.AdminAuditAction;
import com.moewadeul.admin.audit.domain.AdminAuditLog;
import com.moewadeul.admin.audit.domain.AdminAuditTargetType;
import com.moewadeul.common.testsupport.IntegrationTest;
import com.moewadeul.common.testsupport.MemberRepositoryFixture;
import jakarta.persistence.EntityManager;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionTemplate;

@IntegrationTest
class AdminAuditRecorderIntegrationTest {

    @Autowired
    private AdminAuditRecorder recorder;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private MemberRepositoryFixture memberRepository;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Autowired
    private Clock clock;

    private long adminId;

    @BeforeEach
    void setUp() {
        adminId = memberRepository.saveAndFlush(aMember().build()).getId();
    }

    @Test
    @DisplayName("[F-21] 트랜잭션 안에서 기록하면 관리자, 조치, 대상, JSON detail, 기록 시각이 저장된다")
    void recordInTransactionSavesRow() {
        transactionTemplate.executeWithoutResult(status -> recorder.record(
                adminId,
                AdminAuditAction.SANCTION_LIFT,
                AdminAuditTargetType.SANCTION,
                7L,
                Map.of("fromStatus", "ACTIVE", "toStatus", "ENDED_EARLY")));

        List<AdminAuditLog> logs = logs();
        assertThat(logs).hasSize(1);
        AdminAuditLog log = logs.get(0);
        assertThat(log.getAdminId()).isEqualTo(adminId);
        assertThat(log.getAction()).isEqualTo(AdminAuditAction.SANCTION_LIFT);
        assertThat(log.getTargetType()).isEqualTo(AdminAuditTargetType.SANCTION);
        assertThat(log.getTargetId()).isEqualTo(7L);
        assertThat(log.getCreatedAt()).isEqualTo(clock.instant());
        assertThat(log.getDetail()).contains("\"fromStatus\": \"ACTIVE\"").contains("\"toStatus\": \"ENDED_EARLY\"");
    }

    @Test
    @DisplayName("[F-21] detail이 없으면 NULL로 저장한다")
    void recordWithoutDetail() {
        transactionTemplate.executeWithoutResult(status ->
                recorder.record(adminId, AdminAuditAction.SYNC_JOB_RUN, AdminAuditTargetType.SYNC_JOB_RUN, 1L, null));

        assertThat(logs())
                .singleElement()
                .satisfies(log -> assertThat(log.getDetail()).isNull());
    }

    @Test
    @DisplayName("[F-21] 트랜잭션 없이 기록하면 IllegalTransactionStateException을 던지고 아무것도 저장하지 않는다")
    void recordWithoutTransactionIsRejected() {
        assertThatThrownBy(() -> recorder.record(
                        adminId, AdminAuditAction.REPORT_ACTION, AdminAuditTargetType.MEMBER_REPORT, 1L, Map.of()))
                .isInstanceOf(IllegalTransactionStateException.class);

        assertThat(count()).isZero();
    }

    @Test
    @DisplayName("[F-21] 조치와 같은 트랜잭션이 롤백되면 감사 로그도 남지 않는다")
    void rolledBackActionLeavesNoAuditLog() {
        assertThatThrownBy(() -> transactionTemplate.executeWithoutResult(status -> {
                    recorder.record(
                            adminId, AdminAuditAction.REPORT_ACTION, AdminAuditTargetType.MEMBER_REPORT, 1L, Map.of());
                    throw new IllegalStateException("조치 실패");
                }))
                .isInstanceOf(IllegalStateException.class);

        assertThat(count()).isZero();
    }

    private List<AdminAuditLog> logs() {
        return entityManager
                .createQuery("SELECT l FROM AdminAuditLog l ORDER BY l.id", AdminAuditLog.class)
                .getResultList();
    }

    private long count() {
        return entityManager
                .createQuery("SELECT COUNT(l) FROM AdminAuditLog l", Long.class)
                .getSingleResult();
    }
}
