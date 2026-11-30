package com.moewadeul.trust.profile;

import jakarta.validation.constraints.NotBlank;

record WithdrawRequest(@NotBlank String password) {}
