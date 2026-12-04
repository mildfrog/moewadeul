package com.moewadeul.program.enrollment.application;

import com.moewadeul.common.error.BusinessException;
import com.moewadeul.program.catalog.domain.Program;
import com.moewadeul.program.catalog.domain.ProgramRepository;
import com.moewadeul.program.enrollment.domain.ProgramApplication;
import com.moewadeul.program.enrollment.domain.ProgramApplicationRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
class ProgramApplicationLocker {

    private final ProgramRepository programRepository;
    private final ProgramApplicationRepository applicationRepository;

    @Transactional(propagation = Propagation.MANDATORY, isolation = Isolation.READ_COMMITTED)
    Optional<LockedApplication> lock(long applicationId) {
        Optional<Long> programId = applicationRepository.findProgramId(applicationId);
        if (programId.isEmpty()) {
            return Optional.empty();
        }
        Program program = programRepository.findByIdForUpdate(programId.get()).orElseThrow(BusinessException::notFound);
        return applicationRepository
                .findByIdForUpdate(applicationId)
                .map(application -> new LockedApplication(program, application));
    }

    record LockedApplication(Program program, ProgramApplication application) {}
}
