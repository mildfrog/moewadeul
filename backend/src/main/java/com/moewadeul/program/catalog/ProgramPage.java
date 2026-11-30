package com.moewadeul.program.catalog;

import com.moewadeul.common.paging.PageSlice;
import java.time.Instant;

public record ProgramPage(PageSlice<ProgramSummary> slice, Instant nextApplyOpenAt) {}
