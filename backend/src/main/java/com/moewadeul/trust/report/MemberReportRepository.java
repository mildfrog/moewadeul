package com.moewadeul.trust.report;

import java.util.Optional;

interface MemberReportRepository {

    MemberReport saveAndFlush(MemberReport report);

    Optional<MemberReport> findById(Long id);

    Optional<MemberReport> findByIdForUpdate(long id);
}
