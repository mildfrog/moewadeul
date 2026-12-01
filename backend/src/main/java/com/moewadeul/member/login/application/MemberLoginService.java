package com.moewadeul.member.login.application;

import com.moewadeul.common.error.BusinessException;
import com.moewadeul.member.account.application.MemberSessions;
import com.moewadeul.member.account.application.MemberSuspensionService;
import com.moewadeul.member.account.domain.Email;
import com.moewadeul.member.account.domain.Member;
import com.moewadeul.member.account.domain.MemberErrorCode;
import com.moewadeul.member.account.domain.MemberRepository;
import com.moewadeul.member.account.domain.MemberSuspendedException;
import java.time.Clock;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class MemberLoginService {

    private static final int ATTEMPTED_EMAIL_MAX_LENGTH = 254;

    private final MemberRepository memberRepository;
    private final LoginAttemptService loginAttemptService;
    private final PasswordEncoder passwordEncoder;
    private final MemberSuspensionService memberSuspensionService;
    private final MemberSessions memberSessions;
    private final LoginIpFailureLimiter ipFailureLimiter;
    private final Clock clock;

    private final String timingDecoyPasswordHash;

    public MemberLoginService(
            MemberRepository memberRepository,
            LoginAttemptService loginAttemptService,
            PasswordEncoder passwordEncoder,
            MemberSuspensionService memberSuspensionService,
            MemberSessions memberSessions,
            LoginIpFailureLimiter ipFailureLimiter,
            Clock clock) {
        this.memberRepository = memberRepository;
        this.loginAttemptService = loginAttemptService;
        this.passwordEncoder = passwordEncoder;
        this.memberSuspensionService = memberSuspensionService;
        this.memberSessions = memberSessions;
        this.ipFailureLimiter = ipFailureLimiter;
        this.clock = clock;
        this.timingDecoyPasswordHash = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    public LoginResult login(LoginCommand command) {
        ipFailureLimiter.reserve(command.ip());
        boolean failedCredentialCheck = false;
        try {
            String attemptedEmail = normalizeEmail(command.email());
            Member found = findLoginableMember(attemptedEmail);
            Long memberId = found != null ? found.getId() : null;
            loginAttemptService.rejectIfLocked(memberId, attemptedEmail, command.ip());
            // 이 시점부터 BCrypt가 돈다. 인증에 성공하기 전까지 던지는 예외는 모두 실패한 자격 확인으로 센다.
            failedCredentialCheck = true;
            Member authenticated = authenticate(found, memberId, attemptedEmail, command);
            failedCredentialCheck = false;
            Member member = releaseIfSuspensionEnded(authenticated);
            rejectIfSuspended(member);
            loginAttemptService.recordSuccess(member.getId(), attemptedEmail, command.ip());
            return new LoginResult(
                    member.getId(),
                    member.getNickname(),
                    member.getStatus(),
                    member.isEmailVerified(),
                    member.getRole(),
                    member.getPasswordChangedAt());
        } finally {
            if (!failedCredentialCheck) {
                ipFailureLimiter.refund(command.ip());
            }
        }
    }

    public void ensureStillLoginable(LoginResult loggedIn) {
        Member current = memberRepository
                .findById(loggedIn.memberId())
                .filter(found -> !found.isWithdrawn())
                .filter(found -> Objects.equals(found.getPasswordChangedAt(), loggedIn.passwordChangedAt()))
                .orElseThrow(() -> new BusinessException(MemberErrorCode.LOGIN_FAILED));
        rejectIfSuspended(current);
    }

    public void revokeSessionIfMemberChanged(LoginResult loggedIn, String sessionId) {
        try {
            ensureStillLoginable(loggedIn);
        } catch (BusinessException e) {
            memberSessions.invalidate(sessionId);
        }
    }

    private static String normalizeEmail(String rawEmail) {
        try {
            return Email.of(rawEmail).value();
        } catch (IllegalArgumentException e) {
            String lowerCased = rawEmail.toLowerCase(Locale.ROOT);
            return lowerCased.substring(0, Math.min(lowerCased.length(), ATTEMPTED_EMAIL_MAX_LENGTH));
        }
    }

    private Member findLoginableMember(String attemptedEmail) {
        return memberRepository
                .findByEmail(attemptedEmail)
                .filter(found -> !found.isWithdrawn())
                .orElse(null);
    }

    private Member authenticate(Member member, Long memberId, String attemptedEmail, LoginCommand command) {
        String passwordHash = member != null ? member.getPasswordHash() : timingDecoyPasswordHash;
        boolean authenticated = passwordEncoder.matches(command.password(), passwordHash) && member != null;
        loginAttemptService.recordAttemptUnderEmailLock(memberId, attemptedEmail, command.ip(), authenticated);
        if (!authenticated) {
            throw new BusinessException(MemberErrorCode.LOGIN_FAILED);
        }
        return member;
    }

    private Member releaseIfSuspensionEnded(Member member) {
        if (!member.isSuspensionOverAt(clock.instant())) {
            return member;
        }
        memberSuspensionService.releaseIfExpired(member.getId());
        return memberRepository.findById(member.getId()).orElse(member);
    }

    private void rejectIfSuspended(Member member) {
        if (member.isSuspended()) {
            throw new MemberSuspendedException(member.getSuspendedUntil());
        }
    }
}
