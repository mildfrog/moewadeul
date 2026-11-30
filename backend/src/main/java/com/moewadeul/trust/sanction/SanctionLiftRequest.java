package com.moewadeul.trust.sanction;

import jakarta.validation.constraints.NotBlank;

record SanctionLiftRequest(@NotBlank String reason) {}
