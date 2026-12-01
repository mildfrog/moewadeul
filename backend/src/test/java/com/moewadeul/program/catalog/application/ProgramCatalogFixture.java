package com.moewadeul.program.catalog.application;

import com.moewadeul.common.patch.PatchField;
import com.moewadeul.program.management.application.ProgramAdminService;
import com.moewadeul.program.management.application.ProgramReviseCommand;
import com.moewadeul.program.query.application.ProgramQueryService;
import com.moewadeul.program.query.infrastructure.ProgramDetailRow;
import com.moewadeul.program.query.infrastructure.ProgramQueryMapper;
import java.time.Instant;

public class ProgramCatalogFixture {

    private final ProgramAdminService adminService;
    private final ProgramQueryService queryService;
    private final ProgramQueryMapper queryMapper;

    ProgramCatalogFixture(
            ProgramAdminService adminService, ProgramQueryService queryService, ProgramQueryMapper queryMapper) {
        this.adminService = adminService;
        this.queryService = queryService;
        this.queryMapper = queryMapper;
    }

    public void cancel(long adminId, long programId) {
        adminService.cancel(adminId, programId);
    }

    public void reviseTitle(long adminId, long programId, String title) {
        revise(adminId, programId, title, null, null);
    }

    public void reviseCapacity(long adminId, long programId, int capacity) {
        revise(adminId, programId, null, null, capacity);
    }

    public void reviseStartAt(long adminId, long programId, Instant startAt) {
        revise(adminId, programId, null, startAt, null);
    }

    public int remainingSeats(long programId) {
        return queryService.detail(programId, null).remainingSeats();
    }

    public int takenSeatsInDetailQuery(long programId, Instant now) {
        ProgramDetailRow detail = queryMapper.selectDetail(programId, now);
        return detail.capacity() - detail.remainingSeats();
    }

    private void revise(long adminId, long programId, String title, Instant startAt, Integer capacity) {
        adminService.revise(
                adminId,
                programId,
                new ProgramReviseCommand(
                        title, null, PatchField.absent(), null, startAt, null, capacity, null, null, null, null, null));
    }
}
