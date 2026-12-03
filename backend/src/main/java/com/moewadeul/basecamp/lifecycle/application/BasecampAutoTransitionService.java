package com.moewadeul.basecamp.lifecycle.application;

import com.moewadeul.basecamp.lifecycle.domain.Basecamp;
import com.moewadeul.basecamp.lifecycle.domain.BasecampRepository;
import com.moewadeul.basecamp.lifecycle.infrastructure.BasecampAutoTransitionMapper;
import com.moewadeul.common.time.KoreaTime;
import com.moewadeul.common.transaction.OutsideTransaction;
import com.moewadeul.outbox.event.application.OutboxEventRecorder;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Slf4j
@Service
@RequiredArgsConstructor
class BasecampAutoTransitionService {

    static final int BATCH_SIZE = 500;

    private final BasecampAutoTransitionMapper autoTransitionMapper;
    private final BasecampRepository basecampRepository;
    private final OutboxEventRecorder outboxEventRecorder;
    private final TransactionTemplate transaction;
    private final Clock clock;

    public Result run() {
        OutsideTransaction.require("베이스캠프마다 따로 커밋해야 한 건의 실패가 나머지 전환을 되돌리지 않는다.");
        Instant now = clock.instant();
        LocalDate today = KoreaTime.dateOf(now);
        Outcome completed = processAll(
                (afterId, limit) -> autoTransitionMapper.selectDueForCompletionIds(today, afterId, limit),
                basecampId -> complete(basecampId, today, now));
        LocalDate dueStartDate = today.plusDays(1);
        Outcome departed = processAll(
                (afterId, limit) -> autoTransitionMapper.selectDueForDepartureIds(dueStartDate, afterId, limit),
                basecampId -> processDayBeforeDeparture(basecampId, now));
        int failed = completed.failed() + departed.failed();
        log.info(
                "basecamp auto transition completed={} departureProcessed={} failed={}",
                completed.processed(),
                departed.processed(),
                failed);
        return new Result(completed.processed(), departed.processed(), failed);
    }

    boolean processDayBeforeDeparture(long basecampId, Instant now) {
        return transition(basecampId, basecamp -> basecamp.departDayBefore(now));
    }

    boolean complete(long basecampId, LocalDate today, Instant now) {
        return transition(basecampId, basecamp -> basecamp.complete(today, now));
    }

    private boolean transition(long basecampId, Predicate<Basecamp> transition) {
        return transaction.execute(status -> transitionLocked(basecampId, transition));
    }

    private boolean transitionLocked(long basecampId, Predicate<Basecamp> transition) {
        // 베이스캠프 행을 쓰기 잠금으로 읽는 조회가 이 트랜잭션의 첫 조회여야 한다. MySQL의 반복 가능한 읽기에서는
        // 잠그지 않는 조회가 먼저 일어나면 그 시점에 읽기 스냅숏이 정해져서, 잠금을 얻은 뒤에도 먼저 끝난 탈퇴 같은
        // 다른 트랜잭션의 커밋이 보이지 않는다. 그러면 이미 빠진 멤버를 세어 인원을 잘못 판단한다.
        Basecamp basecamp = basecampRepository.findByIdForUpdate(basecampId).orElse(null);
        if (basecamp == null || !transition.test(basecamp)) {
            return false;
        }
        outboxEventRecorder.recordAll(basecamp.pullEvents());
        return true;
    }

    private Outcome processAll(BiFunction<Long, Integer, List<Long>> selector, BasecampProcessor processor) {
        int processed = 0;
        int failed = 0;
        long afterId = 0;
        while (true) {
            List<Long> ids = selector.apply(afterId, BATCH_SIZE);
            for (long basecampId : ids) {
                switch (processOne(processor, basecampId)) {
                    case PROCESSED -> processed++;
                    case FAILED -> failed++;
                    case UNCHANGED -> {}
                }
            }
            if (ids.size() < BATCH_SIZE) {
                return new Outcome(processed, failed);
            }
            afterId = ids.get(ids.size() - 1);
        }
    }

    private ItemResult processOne(BasecampProcessor processor, long basecampId) {
        try {
            return processor.process(basecampId) ? ItemResult.PROCESSED : ItemResult.UNCHANGED;
        } catch (RuntimeException e) {
            log.error("basecamp auto transition failed basecampId={}", basecampId, e);
            return ItemResult.FAILED;
        }
    }

    @FunctionalInterface
    private interface BasecampProcessor {

        boolean process(long basecampId);
    }

    private enum ItemResult {
        PROCESSED,
        UNCHANGED,
        FAILED
    }

    private record Outcome(int processed, int failed) {}

    public record Result(int completed, int departureProcessed, int failed) {}
}
