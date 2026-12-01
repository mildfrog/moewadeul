package com.moewadeul.program.query.application;

import com.moewadeul.common.error.BusinessException;
import com.moewadeul.common.error.EnumParser;
import com.moewadeul.common.paging.PageSlice;
import com.moewadeul.program.catalog.domain.ProgramPhase;
import com.moewadeul.program.catalog.domain.ProgramRepository;
import com.moewadeul.program.enrollment.domain.ProgramApplicationStatus;
import com.moewadeul.program.query.domain.ProgramDetail;
import com.moewadeul.program.query.infrastructure.MyApplicationRow;
import com.moewadeul.program.query.infrastructure.MyProgramApplicationRow;
import com.moewadeul.program.query.infrastructure.ProgramApplicantRow;
import com.moewadeul.program.query.infrastructure.ProgramDetailRow;
import com.moewadeul.program.query.infrastructure.ProgramListRow;
import com.moewadeul.program.query.infrastructure.ProgramQueryMapper;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProgramQueryService {

    private final ProgramRepository programRepository;
    private final ProgramQueryMapper programQueryMapper;
    private final Clock clock;

    @Transactional(readOnly = true)
    public ProgramPageView list(ProgramListQuery query) {
        Instant now = clock.instant();
        List<ProgramListRow> rows = programQueryMapper.selectList(
                query.phase(), now, PageSlice.offsetOf(query.page(), query.size()), PageSlice.fetchSize(query.size()));
        PageSlice<ProgramSummary> slice =
                PageSlice.of(rows, query.page(), query.size()).map(row -> toSummary(row, now));
        return new ProgramPageView(slice, programQueryMapper.selectNextApplyOpenAt(now));
    }

    @Transactional(readOnly = true)
    public ProgramDetail detail(long programId, Long viewerId) {
        Instant now = clock.instant();
        ProgramDetailRow row = programQueryMapper.selectDetail(programId, now);
        if (row == null) {
            throw BusinessException.notFound();
        }
        Boolean vacancyAlertSubscribed =
                viewerId == null ? null : programQueryMapper.existsVacancyAlert(programId, viewerId);
        return toDetail(row, now, findMyApplication(programId, viewerId), vacancyAlertSubscribed);
    }

    @Transactional(readOnly = true)
    public PageSlice<MyProgramApplicationItem> listMine(long memberId, MyProgramApplicationQuery query) {
        Instant now = clock.instant();
        List<MyProgramApplicationRow> rows = programQueryMapper.selectMyApplications(
                memberId,
                query.status(),
                PageSlice.offsetOf(query.page(), query.size()),
                PageSlice.fetchSize(query.size()));
        return PageSlice.of(rows, query.page(), query.size()).map(row -> toMyItem(row, now));
    }

    @Transactional(readOnly = true)
    public PageSlice<ProgramApplicantItem> applicants(long programId, ProgramApplicantQuery query) {
        programRepository.findById(programId).orElseThrow(BusinessException::notFound);
        ProgramApplicationStatus status =
                EnumParser.parseNullable(ProgramApplicationStatus.class, query.status(), "status: 신청 상태가 맞지 않아요.");
        List<ProgramApplicantRow> rows = programQueryMapper.selectApplicants(
                programId, status, PageSlice.offsetOf(query.page(), query.size()), PageSlice.fetchSize(query.size()));
        return PageSlice.of(rows, query.page(), query.size()).map(ProgramQueryService::toApplicantItem);
    }

    private ProgramDetail.MyApplication findMyApplication(long programId, Long viewerId) {
        if (viewerId == null) {
            return null;
        }
        MyApplicationRow row = programQueryMapper.selectLatestApplication(programId, viewerId);
        if (row == null) {
            return null;
        }
        return new ProgramDetail.MyApplication(row.applicationId(), row.status().name(), row.paymentDueAt());
    }

    private static ProgramSummary toSummary(ProgramListRow row, Instant now) {
        ProgramPhase phase = ProgramPhase.of(row.status(), row.applyOpenAt(), row.applyCloseAt(), now);
        return new ProgramSummary(
                row.programId(),
                row.title(),
                row.locationText(),
                row.spotId(),
                row.startAt(),
                row.endAt(),
                row.applyOpenAt(),
                row.applyCloseAt(),
                row.capacity(),
                row.remainingSeats(),
                row.fee(),
                row.overnight(),
                phase);
    }

    private static MyProgramApplicationItem toMyItem(MyProgramApplicationRow row, Instant now) {
        ProgramPhase phase = ProgramPhase.of(row.programStatus(), row.applyOpenAt(), row.applyCloseAt(), now);
        return new MyProgramApplicationItem(
                row.applicationId(),
                row.status(),
                row.paymentDueAt(),
                row.confirmedAt(),
                row.canceledAt(),
                row.cancelReason(),
                row.createdAt(),
                new MyProgramApplicationItem.Program(
                        row.programId(),
                        row.title(),
                        row.locationText(),
                        row.startAt(),
                        row.endAt(),
                        row.fee(),
                        phase));
    }

    private static ProgramDetail toDetail(
            ProgramDetailRow row, Instant now, ProgramDetail.MyApplication mine, Boolean vacancyAlertSubscribed) {
        ProgramPhase phase = ProgramPhase.of(row.status(), row.applyOpenAt(), row.applyCloseAt(), now);
        return new ProgramDetail(
                row.programId(),
                row.title(),
                row.description(),
                row.locationText(),
                row.spotId(),
                row.startAt(),
                row.endAt(),
                row.applyOpenAt(),
                row.applyCloseAt(),
                row.capacity(),
                row.remainingSeats(),
                row.fee(),
                row.paymentDeadlineMinutes(),
                row.overnight(),
                phase.name(),
                mine,
                vacancyAlertSubscribed);
    }

    private static ProgramApplicantItem toApplicantItem(ProgramApplicantRow row) {
        return new ProgramApplicantItem(
                row.applicationId(),
                new ProgramApplicantItem.Applicant(row.memberId(), row.nickname()),
                row.status().name(),
                row.paymentDueAt(),
                row.confirmedAt(),
                row.canceledAt(),
                row.cancelReason() == null ? null : row.cancelReason().name(),
                row.reviewRequestedAt(),
                row.createdAt());
    }
}
