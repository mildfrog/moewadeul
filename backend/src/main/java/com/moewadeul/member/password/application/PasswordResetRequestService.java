package com.moewadeul.member.password.application;

import static com.moewadeul.member.account.domain.MemberGuards.requireRequestIp;

import com.moewadeul.common.error.RateLimitedException;
import com.moewadeul.member.account.application.MailSecretDeriver;
import com.moewadeul.member.account.domain.Email;
import com.moewadeul.member.account.domain.Member;
import com.moewadeul.member.account.domain.MemberErrorCode;
import com.moewadeul.member.account.domain.MemberRepository;
import com.moewadeul.member.password.domain.IssuedPasswordReset;
import com.moewadeul.member.password.domain.PasswordResetEvents;
import com.moewadeul.member.password.domain.PasswordResetRequestPolicy;
import com.moewadeul.member.password.domain.PasswordResetThrottle;
import com.moewadeul.member.password.domain.PasswordResetThrottleRepository;
import com.moewadeul.member.password.domain.PasswordResetToken;
import com.moewadeul.member.password.domain.PasswordResetTokenRepository;
import com.moewadeul.member.password.domain.ResetToken;
import com.moewadeul.member.password.infrastructure.PasswordResetThrottleMapper;
import com.moewadeul.member.password.infrastructure.PasswordResetTokenMapper;
import com.moewadeul.outbox.event.application.OutboxEventRecorder;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PasswordResetRequestService {

    private final MemberRepository memberRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final OutboxEventRecorder outboxEventRecorder;
    private final PasswordResetThrottleRepository throttleRepository;
    private final PasswordResetThrottleMapper throttleMapper;
    private final PasswordResetTokenMapper passwordResetTokenMapper;
    private final MailSecretDeriver mailSecretDeriver;
    private final Clock clock;

    @Transactional
    public void request(String email, String requestIp) {
        requireRequestIp(requestIp);
        Instant now = Instant.now(clock);
        String normalized = Email.of(email).value();

        PasswordResetThrottle ipRow = lockRow(PasswordResetRequestPolicy.ipKey(requestIp), now);
        PasswordResetThrottle emailRow = lockRow(PasswordResetRequestPolicy.emailKey(normalized), now);

        Optional<Duration> blockedFor = longest(
                ipRow.blockedFor(PasswordResetRequestPolicy.IP, now),
                emailRow.blockedFor(PasswordResetRequestPolicy.EMAIL, now));
        if (blockedFor.isPresent()) {
            throw new RateLimitedException(MemberErrorCode.PASSWORD_RESET_LIMITED, blockedFor.get());
        }
        ipRow.record(PasswordResetRequestPolicy.IP, now);
        emailRow.record(PasswordResetRequestPolicy.EMAIL, now);

        memberRepository
                .findByEmail(normalized)
                .filter(PasswordResetRequestService::isTarget)
                .ifPresent(member -> outboxEventRecorder.record(
                        PasswordResetEvents.EVENT_TYPE,
                        PasswordResetEvents.AGGREGATE_TYPE,
                        member.getId(),
                        new PasswordResetEvents.Payload()));
    }

    private PasswordResetThrottle lockRow(String key, Instant now) {
        throttleMapper.insertIfAbsent(key, now);
        return throttleRepository.findByKeyForUpdate(key).orElseThrow(PasswordResetRequestService::throttleRowMissing);
    }

    private static Optional<Duration> longest(Optional<Duration> first, Optional<Duration> second) {
        if (first.isPresent() && second.isPresent()) {
            return first.get().compareTo(second.get()) >= 0 ? first : second;
        }
        return first.isPresent() ? first : second;
    }

    private static IllegalStateException throttleRowMissing() {
        return new IllegalStateException("재설정 요청 한도 행을 만들었는데 읽을 수 없습니다.");
    }

    @Transactional
    public Optional<IssuedPasswordReset> issueFor(long memberId, long outboxEventId) {
        return memberRepository
                .findById(memberId)
                .filter(PasswordResetRequestService::isTarget)
                .flatMap(member -> issue(member, outboxEventId));
    }

    private Optional<IssuedPasswordReset> issue(Member member, long outboxEventId) {
        ResetToken token = ResetToken.fromSeed(
                mailSecretDeriver.derive(MailSecretDeriver.Purpose.PASSWORD_RESET, outboxEventId, member.getId()));
        String tokenHash = ResetToken.hash(token.value());
        Instant now = Instant.now(clock);
        Optional<PasswordResetToken> resent = passwordResetTokenRepository.findByTokenHash(tokenHash);
        if (resent.isEmpty()) {
            replaceLiveToken(member.getId(), tokenHash, now);
        } else if (!resent.get().restartValidityIfUnused(now)) {
            return Optional.empty();
        }
        return Optional.of(new IssuedPasswordReset(member.getEmail(), token.value()));
    }

    private void replaceLiveToken(long memberId, String tokenHash, Instant now) {
        passwordResetTokenMapper.invalidateUnusedTokens(memberId, now);
        passwordResetTokenRepository.save(PasswordResetToken.issue(memberId, tokenHash, now));
    }

    private static boolean isTarget(Member member) {
        return !member.isWithdrawn();
    }
}
