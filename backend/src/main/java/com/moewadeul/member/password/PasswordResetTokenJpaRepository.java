package com.moewadeul.member.password;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface PasswordResetTokenJpaRepository
        extends JpaRepository<PasswordResetToken, Long>, PasswordResetTokenRepository {

    @Override
    PasswordResetToken save(PasswordResetToken token);

    @Override
    Optional<PasswordResetToken> findByTokenHash(String tokenHash);
}
