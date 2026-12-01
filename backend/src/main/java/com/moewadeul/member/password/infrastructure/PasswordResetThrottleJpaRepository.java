package com.moewadeul.member.password.infrastructure;

import com.moewadeul.member.password.domain.PasswordResetThrottle;
import com.moewadeul.member.password.domain.PasswordResetThrottleRepository;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface PasswordResetThrottleJpaRepository
        extends JpaRepository<PasswordResetThrottle, String>, PasswordResetThrottleRepository {

    @Override
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM PasswordResetThrottle t WHERE t.key = :key")
    Optional<PasswordResetThrottle> findByKeyForUpdate(@Param("key") String key);
}
