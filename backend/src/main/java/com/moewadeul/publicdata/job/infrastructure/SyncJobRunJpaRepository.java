package com.moewadeul.publicdata.job.infrastructure;

import com.moewadeul.publicdata.job.domain.SyncJobRun;
import com.moewadeul.publicdata.job.domain.SyncJobRunRepository;
import org.springframework.data.jpa.repository.JpaRepository;

interface SyncJobRunJpaRepository extends JpaRepository<SyncJobRun, Long>, SyncJobRunRepository {}
