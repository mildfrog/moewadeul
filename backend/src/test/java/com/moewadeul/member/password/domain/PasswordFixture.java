package com.moewadeul.member.password.domain;

import com.moewadeul.member.password.application.PasswordChangeCommand;
import com.moewadeul.member.password.application.PasswordChangeService;
import com.moewadeul.member.password.application.PasswordResetConfirmService;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;

public class PasswordFixture {

    private final PasswordResetTokenRepository tokenRepository;
    private final PasswordChangeService changeService;
    private final PasswordResetConfirmService resetConfirmService;
    private final Clock clock;

    PasswordFixture(
            PasswordResetTokenRepository tokenRepository,
            PasswordChangeService changeService,
            PasswordResetConfirmService resetConfirmService,
            Clock clock) {
        this.tokenRepository = tokenRepository;
        this.changeService = changeService;
        this.resetConfirmService = resetConfirmService;
        this.clock = clock;
    }

    public String issueResetToken(long memberId) {
        ResetToken token = ResetToken.generate(new SecureRandom());
        tokenRepository.save(PasswordResetToken.issue(memberId, ResetToken.hash(token.value()), clock.instant()));
        return token.value();
    }

    public Instant change(
            long memberId, String currentPassword, String newPassword, String requestIp, String sessionId) {
        return changeService.change(
                new PasswordChangeCommand(memberId, currentPassword, newPassword, requestIp, sessionId));
    }

    public void confirmReset(String rawToken, String newPassword) {
        resetConfirmService.confirm(rawToken, newPassword);
    }
}
