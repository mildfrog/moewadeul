package com.moewadeul.publicdata.job.infrastructure;

import com.moewadeul.publicdata.job.domain.SyncJobRun;
import com.moewadeul.publicdata.job.domain.SyncJobRunRepository;
import com.moewadeul.publicdata.job.domain.SyncJobStatus;
import com.moewadeul.publicdata.job.domain.SyncJobType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface SyncJobRunJpaRepository extends JpaRepository<SyncJobRun, Long>, SyncJobRunRepository {

    @Override
    SyncJobRun save(SyncJobRun run);

    @Override
    Optional<SyncJobRun> findById(Long id);

    @Override
    Optional<SyncJobRun> findFirstByJobTypeOrderByIdDesc(SyncJobType jobType);

    @Override
    List<SyncJobRun> findByStatus(SyncJobStatus status);

    @Override
    boolean existsByJobTypeAndStatusAndFinishedAtAfter(SyncJobType jobType, SyncJobStatus status, Instant after);

    @Override
    void flush();
}
