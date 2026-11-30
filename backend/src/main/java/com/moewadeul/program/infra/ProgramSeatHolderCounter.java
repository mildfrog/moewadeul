package com.moewadeul.program.infra;

import java.time.Instant;

interface ProgramSeatHolderCounter {

    long countSeatHolders(long programId, Instant now);
}
