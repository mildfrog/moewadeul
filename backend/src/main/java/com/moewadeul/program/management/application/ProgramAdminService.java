package com.moewadeul.program.management.application;

import com.moewadeul.admin.audit.application.AdminAuditRecorder;
import com.moewadeul.admin.audit.domain.AdminAuditAction;
import com.moewadeul.admin.audit.domain.AdminAuditTargetType;
import com.moewadeul.common.error.BusinessException;
import com.moewadeul.common.error.CommonErrorCode;
import com.moewadeul.common.event.ProgramEvents;
import com.moewadeul.idempotency.execution.application.IdempotencyExecutor;
import com.moewadeul.idempotency.execution.application.IdempotentCommand;
import com.moewadeul.outbox.event.application.OutboxEventRecorder;
import com.moewadeul.program.catalog.domain.Program;
import com.moewadeul.program.catalog.domain.ProgramChange;
import com.moewadeul.program.catalog.domain.ProgramDetails;
import com.moewadeul.program.catalog.domain.ProgramRepository;
import com.moewadeul.program.catalog.domain.ProgramRevision;
import com.moewadeul.program.enrollment.application.ProgramSeatReleaseRecorder;
import com.moewadeul.program.enrollment.domain.PaymentRepository;
import com.moewadeul.program.enrollment.domain.ProgramApplication;
import com.moewadeul.program.enrollment.domain.ProgramApplicationRepository;
import com.moewadeul.program.enrollment.domain.ProgramCancelReason;
import com.moewadeul.program.management.domain.ProgramAuditDetails;
import com.moewadeul.program.query.application.ProgramQueryService;
import com.moewadeul.program.query.domain.ProgramDetail;
import com.moewadeul.spot.place.application.ActiveSpotChecker;
import java.time.Clock;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProgramAdminService {

    private final ProgramRepository programRepository;
    private final ProgramApplicationRepository programApplicationRepository;
    private final PaymentRepository paymentRepository;
    private final ProgramQueryService programQueryService;
    private final ActiveSpotChecker activeSpotChecker;
    private final AdminAuditRecorder adminAuditRecorder;
    private final OutboxEventRecorder outboxEventRecorder;
    private final ProgramSeatReleaseRecorder seatReleaseRecorder;
    private final IdempotencyExecutor idempotencyExecutor;
    private final Clock clock;

    public long createOnce(long adminId, String idempotencyKey, ProgramCreateCommand command) {
        return idempotencyExecutor.execute(
                new IdempotentCommand(adminId, idempotencyKey, "POST /api/admin/programs", command),
                HttpStatus.CREATED,
                Long.class,
                () -> create(adminId, command));
    }

    private long create(long adminId, ProgramCreateCommand command) {
        Program program = newProgram(adminId, command, clock.instant());
        requireVisibleSpot(command.spotId());
        Program saved = programRepository.saveAndFlush(program);
        adminAuditRecorder.record(
                adminId,
                AdminAuditAction.PROGRAM_CREATE,
                AdminAuditTargetType.PROGRAM,
                saved.getId(),
                new ProgramAuditDetails.Create(saved.getCapacity(), saved.isOvernight()));
        log.info("program created programId={} adminId={}", saved.getId(), adminId);
        return saved.getId();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ProgramDetail revise(long adminId, long programId, ProgramReviseCommand command) {
        Program program = lockProgram(programId);
        if (command.spotId().present()) {
            requireVisibleSpot(command.spotId().value());
        }
        boolean applicationsExist = programApplicationRepository.existsByProgramId(programId);
        Instant now = clock.instant();
        ProgramChange change = revise(program, command, now, applicationsExist);
        programRepository.saveAndFlush(program);
        programApplicationRepository.capPendingPaymentDueAt(programId, program.getStartAt(), now);
        if (change.isCapacityChanged() && change.capacityAfter() > change.capacityBefore()) {
            seatReleaseRecorder.record(program, now);
        }
        adminAuditRecorder.record(
                adminId,
                AdminAuditAction.PROGRAM_UPDATE,
                AdminAuditTargetType.PROGRAM,
                programId,
                updateDetail(change));
        log.info("program revised programId={} adminId={}", programId, adminId);
        return programQueryService.detail(programId, null);
    }

    @Transactional
    public ProgramCancelResult cancel(long adminId, long programId) {
        Program program = lockProgram(programId);
        Instant now = clock.instant();
        String fromStatus = program.getStatus().name();
        program.cancel(now);
        List<ProgramApplication> activeApplications =
                programApplicationRepository.findActiveByProgramForUpdate(programId);
        Set<Long> paidApplicationIds = new HashSet<>(paymentRepository.findPaidApplicationIdsByProgram(programId));
        int canceledApplicationCount = programApplicationRepository.cancelActiveByProgram(
                programId, ProgramCancelReason.PROGRAM_CANCELED, now);
        int refundedPaymentCount = paymentRepository.refundPaidByProgram(programId, now);
        recordCanceledEvents(programId, activeApplications, paidApplicationIds);
        adminAuditRecorder.record(
                adminId,
                AdminAuditAction.PROGRAM_CANCEL,
                AdminAuditTargetType.PROGRAM,
                programId,
                new ProgramAuditDetails.Cancel(
                        fromStatus, program.getStatus().name(), canceledApplicationCount, refundedPaymentCount));
        log.info(
                "program canceled programId={} adminId={} canceledApplicationCount={} refundedPaymentCount={}",
                programId,
                adminId,
                canceledApplicationCount,
                refundedPaymentCount);
        return new ProgramCancelResult(programId, program.getStatus().name(), canceledApplicationCount);
    }

    private void recordCanceledEvents(
            long programId, List<ProgramApplication> applications, Set<Long> paidApplicationIds) {
        for (ProgramApplication application : applications) {
            long applicationId = application.getId();
            outboxEventRecorder.record(
                    ProgramEvents.APPLICATION_CANCELED,
                    ProgramEvents.APPLICATION_AGGREGATE_TYPE,
                    applicationId,
                    new ProgramEvents.CanceledPayload(
                            applicationId,
                            application.getMemberId(),
                            programId,
                            ProgramCancelReason.PROGRAM_CANCELED.name(),
                            paidApplicationIds.contains(applicationId)));
        }
    }

    private Program lockProgram(long programId) {
        return programRepository.findByIdForUpdate(programId).orElseThrow(BusinessException::notFound);
    }

    private void requireVisibleSpot(Long spotId) {
        if (spotId != null && !activeSpotChecker.isActive(spotId)) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT, "spotId: 지도에 보이는 장소만 연결할 수 있어요.");
        }
    }

    private static Program newProgram(long adminId, ProgramCreateCommand command, Instant now) {
        int paymentDeadlineMinutes = command.paymentDeadlineMinutes() == null
                ? Program.DEFAULT_PAYMENT_DEADLINE_MINUTES
                : command.paymentDeadlineMinutes();
        ProgramDetails details = new ProgramDetails(
                command.title(),
                command.description(),
                command.spotId(),
                command.locationText(),
                command.startAt(),
                command.endAt(),
                command.capacity(),
                command.fee(),
                command.applyOpenAt(),
                command.applyCloseAt(),
                paymentDeadlineMinutes,
                command.overnight());
        try {
            return Program.create(adminId, details, now);
        } catch (IllegalArgumentException e) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT, e.getMessage());
        }
    }

    private static ProgramChange revise(
            Program program, ProgramReviseCommand command, Instant now, boolean applicationsExist) {
        ProgramRevision revision = new ProgramRevision(
                command.title(),
                command.description(),
                command.spotId(),
                command.locationText(),
                command.startAt(),
                command.endAt(),
                command.capacity(),
                command.fee(),
                command.applyOpenAt(),
                command.applyCloseAt(),
                command.paymentDeadlineMinutes(),
                command.overnight());
        try {
            return program.revise(revision, now, applicationsExist);
        } catch (IllegalArgumentException e) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT, e.getMessage());
        }
    }

    private static ProgramAuditDetails.Update updateDetail(ProgramChange change) {
        if (!change.isCapacityChanged()) {
            return new ProgramAuditDetails.Update(change.changedFields(), null, null);
        }
        return new ProgramAuditDetails.Update(change.changedFields(), change.capacityBefore(), change.capacityAfter());
    }
}
