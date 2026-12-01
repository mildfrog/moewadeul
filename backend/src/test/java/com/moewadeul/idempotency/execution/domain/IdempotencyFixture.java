package com.moewadeul.idempotency.execution.domain;

import static org.mockito.Mockito.mock;

import com.moewadeul.idempotency.execution.application.IdempotencyExecutor;
import java.time.Duration;
import java.time.Instant;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

public class IdempotencyFixture {

    public static final Duration ABANDONED_AFTER = IdempotencyRecord.ABANDONED_AFTER;

    private final IdempotencyRecordRepository repository;

    IdempotencyFixture(IdempotencyRecordRepository repository) {
        this.repository = repository;
    }

    public void claim(long memberId, String key, String requestHash, Instant now) {
        repository.saveAndFlush(IdempotencyRecord.claim(memberId, key, requestHash, now));
    }

    /** 컨트롤러 슬라이스 테스트가 실제 {@link IdempotencyExecutor}를 저장소 없이 쓰게 한다. */
    @TestConfiguration(proxyBeanMethods = false)
    @Import(IdempotencyExecutor.class)
    public static class WebSlice {

        @Bean
        IdempotencyRecordRepository idempotencyRecordRepository() {
            return mock(IdempotencyRecordRepository.class);
        }
    }
}
