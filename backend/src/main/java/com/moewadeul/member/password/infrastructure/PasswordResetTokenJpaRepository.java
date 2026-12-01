package com.moewadeul.member.password.infrastructure;

import com.moewadeul.member.password.domain.PasswordResetToken;
import com.moewadeul.member.password.domain.PasswordResetTokenRepository;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface PasswordResetTokenJpaRepository
        extends JpaRepository<PasswordResetToken, Long>, PasswordResetTokenRepository {

    @Override
    PasswordResetToken save(PasswordResetToken token);

    @Override
    Optional<PasswordResetToken> findByTokenHash(String tokenHash);
}
