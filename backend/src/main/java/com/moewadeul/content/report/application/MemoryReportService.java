package com.moewadeul.content.report.application;

import com.moewadeul.common.error.BusinessException;
import com.moewadeul.content.memory.domain.Memory;
import com.moewadeul.content.memory.domain.MemoryErrorCode;
import com.moewadeul.content.memory.domain.MemoryRepository;
import com.moewadeul.content.report.domain.MemoryReport;
import com.moewadeul.content.report.domain.MemoryReportRepository;
import com.moewadeul.moderation.review.application.ReportQueue;
import com.moewadeul.moderation.review.domain.ReportIntake;
import com.moewadeul.moderation.review.domain.ReportTargetKind;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MemoryReportService {

    private static final ReportIntake REPORT_INTAKE =
            new ReportIntake("uk_memory_report_memory_reporter", MemoryErrorCode.MEMORY_ALREADY_REPORTED);

    private final MemoryRepository memoryRepository;
    private final MemoryReportRepository memoryReportRepository;
    private final ReportQueue reportQueue;
    private final Clock clock;

    @Transactional
    public void report(long memberId, long memoryId, ContentReportCommand command) {
        reportQueue.enter(ReportTargetKind.MEMORY, memoryId);
        Memory memory = memoryRepository
                .findById(memoryId)
                .filter(Memory::isVisibleToOthers)
                .orElseThrow(BusinessException::notFound);
        Instant now = clock.instant();
        long unreviewedReportCount = REPORT_INTAKE.accept(
                () -> memoryReportRepository.existsByMemoryIdAndReporterId(memoryId, memberId),
                () -> memoryReportRepository.saveAndFlush(
                        MemoryReport.of(memoryId, memberId, command.reason(), command.content(), now)),
                () -> memoryReportRepository.countByMemoryIdAndReviewedAtIsNull(memoryId));
        if (reportQueue.lockIfReachesPendingReview(memory, unreviewedReportCount)) {
            memory.receiveReport(unreviewedReportCount, now);
        }
    }
}
