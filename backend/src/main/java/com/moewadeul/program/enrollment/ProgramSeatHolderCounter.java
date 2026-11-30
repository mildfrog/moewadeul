package com.moewadeul.program.enrollment;

import java.time.Instant;

interface ProgramSeatHolderCounter {

    long countSeatHolders(long programId, Instant now);
}
