package com.moewadeul.member.password;

import java.util.Optional;

public interface PasswordResetThrottleRepository {

    Optional<PasswordResetThrottle> findByKeyForUpdate(String key);
}
