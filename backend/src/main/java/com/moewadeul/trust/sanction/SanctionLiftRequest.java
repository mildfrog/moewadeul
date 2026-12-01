package com.moewadeul.trust.sanction;

import jakarta.validation.constraints.NotNull;

record SanctionLiftRequest(@NotNull SanctionLiftReason reason) {}
