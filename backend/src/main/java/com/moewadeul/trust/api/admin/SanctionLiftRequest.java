package com.moewadeul.trust.api.admin;

import jakarta.validation.constraints.NotBlank;

record SanctionLiftRequest(@NotBlank String reason) {}
