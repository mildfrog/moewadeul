package com.moewadeul.trust.sanction.presentation;

import com.moewadeul.trust.sanction.domain.SanctionLiftReason;
import jakarta.validation.constraints.NotNull;

record SanctionLiftRequest(@NotNull SanctionLiftReason reason) {}
