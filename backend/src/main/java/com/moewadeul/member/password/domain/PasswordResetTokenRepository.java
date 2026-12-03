package com.moewadeul.member.password.domain;

import java.util.Optional;
import org.springframework.data.repository.Repository;

public interface PasswordResetTokenRepository extends Repository<PasswordResetToken, Long> {

    PasswordResetToken save(PasswordResetToken token);

    Optional<PasswordResetToken> findByTokenHash(String tokenHash);
}
