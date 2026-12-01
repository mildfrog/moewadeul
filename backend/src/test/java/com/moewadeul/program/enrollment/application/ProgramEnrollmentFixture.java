package com.moewadeul.program.enrollment.application;

import com.moewadeul.program.enrollment.domain.ProgramCancelReason;

public class ProgramEnrollmentFixture {

    private final ProgramApplyService applyService;
    private final ProgramPaymentService paymentService;
    private final ProgramVacancyAlertService vacancyAlertService;
    private final ProgramSanctionCleanupService sanctionCleanupService;

    ProgramEnrollmentFixture(
            ProgramApplyService applyService,
            ProgramPaymentService paymentService,
            ProgramVacancyAlertService vacancyAlertService,
            ProgramSanctionCleanupService sanctionCleanupService) {
        this.applyService = applyService;
        this.paymentService = paymentService;
        this.vacancyAlertService = vacancyAlertService;
        this.sanctionCleanupService = sanctionCleanupService;
    }

    public void apply(long memberId, long programId) {
        applyService.apply(memberId, programId);
    }

    public void cancel(long memberId, long applicationId) {
        paymentService.cancel(memberId, applicationId);
    }

    public boolean subscribeVacancyAlert(long memberId, long programId) {
        return vacancyAlertService.subscribe(memberId, programId);
    }

    public void unsubscribeVacancyAlert(long memberId, long programId) {
        vacancyAlertService.unsubscribe(memberId, programId);
    }

    public void cleanUpSanctioned(long memberId) {
        sanctionCleanupService.cleanUp(memberId, ProgramCancelReason.SANCTIONED);
    }
}
