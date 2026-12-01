package com.moewadeul.program.enrollment.presentation;

import com.moewadeul.program.enrollment.domain.PaymentMethod;
import jakarta.validation.constraints.NotNull;

record ProgramPayRequest(@NotNull PaymentMethod method) {}
