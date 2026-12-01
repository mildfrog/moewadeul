package com.moewadeul.trust.profile.presentation;

import jakarta.validation.constraints.NotBlank;

record WithdrawRequest(@NotBlank String password) {}
