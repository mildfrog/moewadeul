package com.moewadeul.admin.api.trust;

import jakarta.validation.constraints.NotBlank;

record SanctionLiftRequest(@NotBlank String reason) {}
