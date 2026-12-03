package com.moewadeul.program.enrollment.domain;

import java.time.Instant;

public interface ProgramSeatHolderRepository {

    long countSeatHolders(long programId, Instant now);
}
