package com.moewadeul.program.catalog.application;

import com.moewadeul.common.paging.PageSlice;
import java.time.Instant;

public record ProgramPageView(PageSlice<ProgramSummary> slice, Instant nextApplyOpenAt) {}
