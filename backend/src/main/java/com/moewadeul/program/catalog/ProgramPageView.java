package com.moewadeul.program.catalog;

import com.moewadeul.common.paging.PageSlice;
import java.time.Instant;

record ProgramPageView(PageSlice<ProgramSummary> slice, Instant nextApplyOpenAt) {}
