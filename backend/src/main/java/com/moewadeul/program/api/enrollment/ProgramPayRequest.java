package com.moewadeul.program.api.enrollment;

import jakarta.validation.constraints.NotNull;

record ProgramPayRequest(@NotNull PaymentMethod method) {}
