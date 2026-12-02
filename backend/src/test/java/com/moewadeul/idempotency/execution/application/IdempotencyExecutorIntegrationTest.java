package com.moewadeul.idempotency.execution.application;

import static com.moewadeul.common.testsupport.IdempotencyRecordRowFixture.anIdempotencyRecord;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.moewadeul.common.error.BusinessException;
import com.moewadeul.common.error.CommonErrorCode;
import com.moewadeul.common.testsupport.IdempotencyRecordRowFixture;
import com.moewadeul.common.testsupport.IntegrationTest;
import com.moewadeul.common.testsupport.MemberFixture;
import com.moewadeul.common.testsupport.MutableClock;
import com.moewadeul.idempotency.execution.domain.IdempotencyErrorCode;
import com.moewadeul.idempotency.execution.domain.IdempotencyRecord;
import com.moewadeul.idempotency.execution.domain.IdempotencyRecordId;
import com.moewadeul.idempotency.execution.domain.IdempotencyRecordRepository;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

@Tag("concurrency")
@IntegrationTest
class IdempotencyExecutorIntegrationTest {

    private static final String OPERATION = "POST /api/programs/1/applications";

    @Autowired
    private MemberFixture memberFixture;

    @Autowired
    private IdempotencyExecutor executor;

    @Autowired
    private IdempotencyRecordRepository repository;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private IdempotencyRecordRowFixture recordFixture;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Autowired
    private MutableClock clock;

    record Result(long id, String name) {}

    private static final String EXPIRE_KEY_1 =
            "UPDATE idempotency_record SET created_at = created_at - INTERVAL 1 HOUR WHERE member_id = ? AND idempotency_key = 'key-1'";
    private static final Duration SLOWEST_LIVE_REQUEST = Duration.ofSeconds(210);
    private static final Duration CRASH_RECOVERY = Duration.ofMinutes(5);

    @Test
    @DisplayName("[NFR-03] 첫 요청은 실행해 완료로 저장하고, 같은 키로 다시 보내면 action 없이 같은 값을 돌려준다")
    void replaysStoredResult() {
        long memberId = memberFixture.save().getId();
        AtomicInteger calls = new AtomicInteger();

        Result first = run(memberId, "key-1", OPERATION, Map.of("a", 1), () -> {
            calls.incrementAndGet();
            return new Result(7, "신청");
        });
        Result second = run(memberId, "key-1", OPERATION, Map.of("a", 1), () -> {
            calls.incrementAndGet();
            return new Result(8, "다른 값");
        });

        assertThat(calls.get()).isEqualTo(1);
        assertThat(first).isEqualTo(new Result(7, "신청"));
        assertThat(second).isEqualTo(first);
        IdempotencyRecord stored =
                repository.findById(new IdempotencyRecordId(memberId, "key-1")).orElseThrow();
        assertThat(stored.isCompleted()).isTrue();
        assertThat(stored.getResponseStatus()).isEqualTo((short) 201);
    }

    @Test
    @DisplayName("[NFR-03] 같은 키에 본문이 다르면 IDEMPOTENCY_KEY_REUSED")
    void differentPayloadWithSameKeyIsRejected() {
        long memberId = memberFixture.save().getId();
        run(memberId, "key-1", OPERATION, Map.of("a", 1), () -> new Result(1, "x"));

        assertThatThrownBy(() -> run(memberId, "key-1", OPERATION, Map.of("a", 2), () -> new Result(2, "y")))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(IdempotencyErrorCode.IDEMPOTENCY_KEY_REUSED));
    }

    @Test
    @DisplayName("[NFR-03] 같은 키에 operation이 다르면 IDEMPOTENCY_KEY_REUSED")
    void differentOperationWithSameKeyIsRejected() {
        long memberId = memberFixture.save().getId();
        run(memberId, "key-1", OPERATION, null, () -> new Result(1, "x"));

        assertThatThrownBy(() -> run(memberId, "key-1", "POST /api/payments/1", null, () -> new Result(2, "y")))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(IdempotencyErrorCode.IDEMPOTENCY_KEY_REUSED));
    }

    @Test
    @DisplayName("[NFR-03] 회원이 다르면 같은 키도 따로 실행한다")
    void sameKeyOfDifferentMembersRunsSeparately() {
        long member1 = memberFixture.save().getId();
        long member2 = memberFixture.save().getId();
        AtomicInteger calls = new AtomicInteger();

        run(member1, "key-1", OPERATION, null, () -> new Result(calls.incrementAndGet(), "a"));
        Result second = run(member2, "key-1", OPERATION, null, () -> new Result(calls.incrementAndGet(), "b"));

        assertThat(calls.get()).isEqualTo(2);
        assertThat(second).isEqualTo(new Result(2, "b"));
    }

    @Test
    @DisplayName("[NFR-03] 응답 없는 선점 행이 있으면 IDEMPOTENCY_IN_PROGRESS이고 action을 부르지 않는다")
    void inProgressRowIsConflict() {
        long memberId = memberFixture.save().getId();
        run(memberId, "key-1", OPERATION, null, () -> new Result(1, "x"));
        jdbc.update("UPDATE idempotency_record SET response_status = NULL, response_body = NULL");
        AtomicInteger calls = new AtomicInteger();

        assertThatThrownBy(() -> run(memberId, "key-1", OPERATION, null, () -> {
                    calls.incrementAndGet();
                    return new Result(2, "y");
                }))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(IdempotencyErrorCode.IDEMPOTENCY_IN_PROGRESS));
        assertThat(calls.get()).isZero();
    }

    @Test
    @DisplayName("[NFR-03] 서버가 작업 도중 죽어 선점만 남으면, 하루 정리를 기다리지 않고 5분 뒤 같은 키로 다시 보낸 요청이 작업을 한 번 실행하고 그 결과를 재전송에도 돌려준다")
    void abandonedClaimIsTakenOver() {
        long memberId = memberFixture.save().getId();
        leaveAbandonedClaim(memberId, "key-1", Map.of("a", 1));
        AtomicInteger calls = new AtomicInteger();

        Result retried =
                run(memberId, "key-1", OPERATION, Map.of("a", 1), () -> new Result(calls.incrementAndGet(), "재시도"));
        Result replayed =
                run(memberId, "key-1", OPERATION, Map.of("a", 1), () -> new Result(calls.incrementAndGet(), "또"));

        assertThat(retried).isEqualTo(new Result(1, "재시도"));
        assertThat(replayed).isEqualTo(retried);
        assertThat(calls.get()).isEqualTo(1);
    }

    @Test
    @DisplayName("[NFR-03] 사진 확인이 3분 30초 걸린 요청에 화면이 같은 키로 다시 보내도 넘겨받지 않고 409, 원래 요청이 한 번 커밋한다")
    void retryDoesNotTakeOverSlowestLiveRequest() {
        long memberId = memberFixture.save().getId();
        AtomicInteger calls = new AtomicInteger();

        Result original = run(
                memberId,
                "key-1",
                OPERATION,
                null,
                () -> {
                    clock.advance(SLOWEST_LIVE_REQUEST);
                    assertThatThrownBy(() -> onOtherThread(() -> run(
                                    memberId,
                                    "key-1",
                                    OPERATION,
                                    null,
                                    () -> new Result(calls.incrementAndGet(), "재전송"))))
                            .hasCauseInstanceOf(BusinessException.class)
                            .cause()
                            .satisfies(e -> assertThat(((BusinessException) e).getErrorCode())
                                    .isEqualTo(IdempotencyErrorCode.IDEMPOTENCY_IN_PROGRESS));
                },
                () -> new Result(calls.incrementAndGet(), "원래 요청"));

        assertThat(original).isEqualTo(new Result(1, "원래 요청"));
        assertThat(run(memberId, "key-1", OPERATION, null, () -> new Result(calls.incrementAndGet(), "또")))
                .isEqualTo(original);
        assertThat(calls.get()).isEqualTo(1);
    }

    @Test
    @DisplayName("[NFR-03] 오래된 선점이어도 본문이 다르면 넘겨받지 않고 IDEMPOTENCY_KEY_REUSED")
    void abandonedClaimOfDifferentRequestIsNotTakenOver() {
        long memberId = memberFixture.save().getId();
        leaveAbandonedClaim(memberId, "key-1", Map.of("a", 1));

        assertThatThrownBy(() -> run(memberId, "key-1", OPERATION, Map.of("a", 2), () -> new Result(1, "x")))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(IdempotencyErrorCode.IDEMPOTENCY_KEY_REUSED));
    }

    @Test
    @DisplayName("[NFR-03] 살아 있지만 느린 요청이 선점을 빼앗기면 그 작업은 롤백되고, 넘겨받은 요청의 결과와 기록은 그대로 남는다")
    void slowRequestThatLostItsClaimRollsBack() {
        long memberId = memberFixture.save().getId();

        assertThatThrownBy(() -> run(memberId, "key-1", OPERATION, null, () -> {
                    recordFixture.insert(anIdempotencyRecord(memberId, "slow-request-effect"));
                    Result taken = onOtherThread(() -> {
                        jdbc.update(EXPIRE_KEY_1, memberId);
                        return run(memberId, "key-1", OPERATION, null, () -> new Result(2, "넘겨받음"));
                    });
                    assertThat(taken).isEqualTo(new Result(2, "넘겨받음"));
                    return new Result(1, "느린 요청");
                }))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(IdempotencyErrorCode.IDEMPOTENCY_IN_PROGRESS));

        assertThat(jdbc.queryForObject(
                        "SELECT COUNT(*) FROM idempotency_record WHERE idempotency_key = 'slow-request-effect'",
                        Integer.class))
                .isZero();
        assertThat(run(memberId, "key-1", OPERATION, null, () -> new Result(3, "또")))
                .isEqualTo(new Result(2, "넘겨받음"));
    }

    @Test
    @DisplayName("[NFR-03] 넘겨받은 요청이 실패해도 그사이 다른 요청이 넘겨받은 선점은 지우지 않는다")
    void failedRequestDoesNotReleaseClaimItLost() {
        long memberId = memberFixture.save().getId();
        BusinessException failure = new BusinessException(CommonErrorCode.ACCESS_DENIED);

        assertThatThrownBy(() -> run(memberId, "key-1", OPERATION, null, () -> {
                    onOtherThread(() -> jdbc.update(EXPIRE_KEY_1, memberId));
                    throw failure;
                }))
                .isSameAs(failure);

        assertThat(count()).isEqualTo(1);
    }

    @Test
    @DisplayName("[NFR-03] action이 BusinessException을 던지면 선점 행을 지우고, 같은 키로 다시 보내면 다시 실행한다")
    void failedActionReleasesClaim() {
        long memberId = memberFixture.save().getId();
        BusinessException failure = new BusinessException(CommonErrorCode.ACCESS_DENIED);

        assertThatThrownBy(() -> run(memberId, "key-1", OPERATION, null, () -> {
                    throw failure;
                }))
                .isSameAs(failure);
        assertThat(count()).isZero();

        Result retried = run(memberId, "key-1", OPERATION, null, () -> new Result(3, "재시도"));

        assertThat(retried).isEqualTo(new Result(3, "재시도"));
        assertThat(count()).isEqualTo(1);
    }

    @Test
    @DisplayName("[NFR-03] 트랜잭션 전 검사는 선점 뒤 한 번만 돌고 같은 키 재전송에서는 돌지 않는다")
    void precheckOutsideTransactionRunsOnlyForTheFirstRequest() {
        long memberId = memberFixture.save().getId();
        AtomicInteger checks = new AtomicInteger();

        run(memberId, "key-1", OPERATION, null, checks::incrementAndGet, () -> new Result(1, "x"));
        run(memberId, "key-1", OPERATION, null, checks::incrementAndGet, () -> new Result(2, "y"));

        assertThat(checks.get()).isEqualTo(1);
    }

    @Test
    @DisplayName("[NFR-03] 트랜잭션 전 검사가 실패하면 action 없이 선점 행을 지우고, 같은 키로 다시 보내면 다시 실행한다")
    void failedBeforeTransactionStepReleasesClaim() {
        long memberId = memberFixture.save().getId();
        BusinessException failure = new BusinessException(CommonErrorCode.INVALID_INPUT);
        AtomicInteger calls = new AtomicInteger();

        assertThatThrownBy(() -> run(
                        memberId,
                        "key-1",
                        OPERATION,
                        null,
                        () -> {
                            throw failure;
                        },
                        () -> new Result(calls.incrementAndGet(), "x")))
                .isSameAs(failure);
        assertThat(calls.get()).isZero();
        assertThat(count()).isZero();

        Result retried = run(memberId, "key-1", OPERATION, null, () -> new Result(calls.incrementAndGet(), "x"));

        assertThat(retried).isEqualTo(new Result(1, "x"));
        assertThat(count()).isEqualTo(1);
    }

    @Test
    @DisplayName("[NFR-03] 키가 없으면 IDEMPOTENCY_KEY_REQUIRED, 형식이 틀리면 INVALID_INPUT")
    void rejectsMissingAndMalformedKey() {
        long memberId = memberFixture.save().getId();

        assertThatThrownBy(() -> run(memberId, null, OPERATION, null, () -> new Result(1, "x")))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(IdempotencyErrorCode.IDEMPOTENCY_KEY_REQUIRED));
        assertThatThrownBy(() -> run(memberId, "bad key", OPERATION, null, () -> new Result(1, "x")))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(CommonErrorCode.INVALID_INPUT));
        assertThat(count()).isZero();
    }

    @Test
    @DisplayName("[NFR-03] 대소문자만 다른 키는 같은 키로 본다")
    void keysDifferingOnlyByCaseAreTheSame() {
        long memberId = memberFixture.save().getId();
        AtomicInteger calls = new AtomicInteger();

        run(memberId, "Key-A", OPERATION, null, () -> new Result(calls.incrementAndGet(), "x"));
        Result second = run(memberId, "key-a", OPERATION, null, () -> new Result(calls.incrementAndGet(), "y"));

        assertThat(calls.get()).isEqualTo(1);
        assertThat(second).isEqualTo(new Result(1, "x"));
    }

    @Test
    @DisplayName("[NFR-03] 없는 회원으로 선점하면 외래 키 실패가 그대로 올라오고 IDEMPOTENCY_IN_PROGRESS가 아니다")
    void foreignKeyFailureIsNotInProgress() {
        long missingMemberId = memberFixture.save().getId() + 1_000;
        AtomicInteger calls = new AtomicInteger();

        assertThatThrownBy(() -> run(missingMemberId, "key-1", OPERATION, null, () -> {
                    calls.incrementAndGet();
                    return new Result(1, "x");
                }))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThat(calls.get()).isZero();
        assertThat(count()).isZero();
    }

    @Test
    @DisplayName("[NFR-03] 트랜잭션 안에서 부르면 IllegalStateException")
    void rejectsCallInsideTransaction() {
        long memberId = memberFixture.save().getId();

        assertThatThrownBy(() -> transactionTemplate.execute(
                        status -> run(memberId, "key-1", OPERATION, null, () -> new Result(1, "x"))))
                .isInstanceOf(IllegalStateException.class);
        assertThat(count()).isZero();
    }

    private Result run(long memberId, String key, String operation, Object payload, Supplier<Result> action) {
        return executor.execute(
                new IdempotentCommand(memberId, key, operation, payload), HttpStatus.CREATED, Result.class, action);
    }

    private Result run(
            long memberId,
            String key,
            String operation,
            Object payload,
            Runnable precheckOutsideTransaction,
            Supplier<Result> action) {
        return executor.execute(
                new IdempotentCommand(memberId, key, operation, payload),
                HttpStatus.CREATED,
                Result.class,
                precheckOutsideTransaction,
                action);
    }

    private void leaveAbandonedClaim(long memberId, String key, Object payload) {
        run(memberId, key, OPERATION, payload, () -> new Result(0, "죽기 전"));
        jdbc.update("UPDATE idempotency_record SET response_status = NULL, response_body = NULL");
        clock.advance(CRASH_RECOVERY);
    }

    private static <T> T onOtherThread(Supplier<T> work) {
        return CompletableFuture.supplyAsync(work).join();
    }

    private int count() {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM idempotency_record", Integer.class);
        return count == null ? 0 : count;
    }
}
