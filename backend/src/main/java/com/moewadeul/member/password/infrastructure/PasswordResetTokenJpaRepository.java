package com.moewadeul.member.password.infrastructure;

import com.moewadeul.member.password.domain.PasswordResetToken;
import com.moewadeul.member.password.domain.PasswordResetTokenRepository;
import org.springframework.data.jpa.repository.JpaRepository;

interface PasswordResetTokenJpaRepository
        extends JpaRepository<PasswordResetToken, Long>, PasswordResetTokenRepository {}
