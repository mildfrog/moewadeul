package com.moewadeul.member.password.domain;

import java.util.Optional;

public interface PasswordResetThrottleRepository {

    Optional<PasswordResetThrottle> findByKeyForUpdate(String key);
}
