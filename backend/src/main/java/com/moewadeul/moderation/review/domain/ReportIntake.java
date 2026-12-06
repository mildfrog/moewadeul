package com.moewadeul.moderation.review.domain;

import com.moewadeul.common.error.BusinessException;
import com.moewadeul.common.error.ErrorCode;
import com.moewadeul.common.error.UniqueViolations;
import java.util.function.BooleanSupplier;
import java.util.function.LongSupplier;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.modulith.NamedInterface;

/** 미검토 수가 정확하려면 호출하는 트랜잭션이 먼저 {@code ReportQueue.enter}로 줄을 서야 한다. */
@NamedInterface(name = "api", propagate = false)
public record ReportIntake(String uniqueConstraint, ErrorCode alreadyReported) {

    public long accept(BooleanSupplier alreadyExists, Runnable saveAndFlush, LongSupplier countUnreviewed) {
        if (alreadyExists.getAsBoolean()) {
            throw new BusinessException(alreadyReported);
        }
        try {
            saveAndFlush.run();
        } catch (DataIntegrityViolationException e) {
            throw UniqueViolations.translate(e, uniqueConstraint, alreadyReported);
        }
        return countUnreviewed.getAsLong();
    }
}
