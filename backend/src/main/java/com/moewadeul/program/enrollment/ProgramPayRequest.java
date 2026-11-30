package com.moewadeul.program.enrollment;

import jakarta.validation.constraints.NotNull;

record ProgramPayRequest(@NotNull PaymentMethod method) {}
