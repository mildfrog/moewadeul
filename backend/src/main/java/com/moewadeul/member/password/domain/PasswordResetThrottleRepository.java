package com.moewadeul.member.password.domain;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface PasswordResetThrottleRepository extends Repository<PasswordResetThrottle, String> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM PasswordResetThrottle t WHERE t.key = :key")
    Optional<PasswordResetThrottle> findByKeyForUpdate(@Param("key") String key);
}
