package com.moewadeul.member.password;

import java.util.Optional;

interface PasswordResetThrottleRepository {

    Optional<PasswordResetThrottle> findByKeyForUpdate(String key);
}
