package com.moewadeul.program.enrollment.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.moewadeul.common.testsupport.IntegrationTest;
import com.moewadeul.common.testsupport.MemberRepositoryFixture;
import com.moewadeul.common.testsupport.MutableClock;
import com.moewadeul.program.enrollment.application.ProgramApplyFixture;
import com.moewadeul.program.enrollment.domain.ProgramApplication;
import com.moewadeul.program.enrollment.domain.ProgramApplicationStatus;
import com.moewadeul.program.enrollment.domain.ProgramSeatHolderRepository;
import com.moewadeul.program.enrollment.domain.SeatClaim;
import com.moewadeul.program.management.application.ProgramCatalogFixture;
import jakarta.persistence.EntityManager;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

@IntegrationTest
class ProgramSeatSqlParityIntegrationTest {

    private static final Instant NOW = MutableClock.DEFAULT_INSTANT;
    private static final List<Duration> DUE_OFFSETS =
            List.of(Duration.ofSeconds(-1), Duration.ZERO, Duration.ofSeconds(1));

    @Autowired
    private ProgramSeatHolderRepository seatHolderRepository;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private ProgramApplicationMapper applicationMapper;

    @Autowired
    private ProgramCatalogFixture catalog;

    @Autowired
    private MemberRepositoryFixture memberRepository;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private TransactionTemplate transactionTemplate;

    private ProgramApplyFixture fixture;

    @BeforeEach
    void setUp() {
        fixture = new ProgramApplyFixture(jdbc, memberRepository);
    }

    @Test
    @DisplayName("[PG-03] 좌석 점유 수는 도메인 저장소·MyBatis 집계·남은 자리 조회가 모두 ProgramApplication.isSeatHolderAt과 같다")
    void everySeatCountAgreesWithDomainRule() {
        // given
        SeatCase program = insertEveryStatusAndPaymentDue();

        // when
        long domainCount = seatHolderRepository.countSeatHolders(program.id(), NOW);
        long mapperCount = applicationMapper.countSeatHolders(program.id(), NOW);
        int detailTaken = catalog.takenSeatsInDetailQuery(program.id(), NOW);

        // then
        assertThat(program.expectedHolders()).isPositive().isLessThan(program.totalRows());
        assertThat(domainCount).isEqualTo(program.expectedHolders());
        assertThat(mapperCount).isEqualTo(program.expectedHolders());
        assertThat(detailTaken).isEqualTo(program.expectedHolders());
    }

    @Test
    @DisplayName("[PG-03] insertIfSeatAvailable은 정원이 도메인이 센 점유 수와 같으면 0, 하나 더 크면 1을 돌려준다")
    void insertIfSeatAvailableAgreesWithDomainRule() {
        // given
        SeatCase program = insertEveryStatusAndPaymentDue();
        int expected = program.expectedHolders();

        // when
        updateCapacity(program.id(), expected);
        int atCapacity = applicationMapper.insertIfSeatAvailable(claim(program.id()));
        updateCapacity(program.id(), expected + 1);
        int belowCapacity = applicationMapper.insertIfSeatAvailable(claim(program.id()));

        // then
        assertThat(atCapacity).isZero();
        assertThat(belowCapacity).isEqualTo(1);
    }

    @Test
    @DisplayName("[PG-03] 같은 트랜잭션에서 취소한 신청은 바로 이어 센 좌석 점유 수에서 빠진다")
    void countSeesCancellationInSameTransactionWithoutPriorQuery() {
        // given
        long programId = fixture.saveProgram(2, false);
        long canceledId = fixture.saveApplication(
                programId, fixture.saveMember(), "PENDING_PAYMENT", NOW.plus(Duration.ofMinutes(15)));
        fixture.saveApplication(programId, fixture.saveMember(), "CONFIRMED", NOW.plus(Duration.ofMinutes(15)));

        // when
        long count = transactionTemplate.execute(status -> {
            entityManager.find(ProgramApplication.class, canceledId).cancelByMember(NOW, NOW);
            return seatHolderRepository.countSeatHolders(programId, NOW);
        });

        // then
        assertThat(count).isEqualTo(1);
    }

    private SeatCase insertEveryStatusAndPaymentDue() {
        int total = DUE_OFFSETS.size() * ProgramApplicationStatus.values().length;
        long programId = fixture.saveProgram(total, false);
        for (ProgramApplicationStatus status : ProgramApplicationStatus.values()) {
            for (Duration offset : DUE_OFFSETS) {
                fixture.saveApplication(programId, fixture.saveMember(), status.name(), NOW.plus(offset));
            }
        }
        int expected = (int) entityManager
                .createQuery(
                        "SELECT a FROM ProgramApplication a WHERE a.programId = :programId", ProgramApplication.class)
                .setParameter("programId", programId)
                .getResultList()
                .stream()
                .filter(application -> application.isSeatHolderAt(NOW))
                .count();
        return new SeatCase(programId, total, expected);
    }

    private void updateCapacity(long programId, int capacity) {
        jdbc.update("UPDATE program SET capacity = ? WHERE id = ?", capacity, programId);
    }

    private SeatClaim claim(long programId) {
        return new SeatClaim(programId, fixture.saveMember(), NOW.plus(Duration.ofMinutes(15)), NOW);
    }

    private record SeatCase(long id, int totalRows, int expectedHolders) {}
}
