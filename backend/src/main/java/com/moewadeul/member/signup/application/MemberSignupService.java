package com.moewadeul.member.signup.application;

import com.moewadeul.common.error.BusinessException;
import com.moewadeul.common.error.CommonErrorCode;
import com.moewadeul.common.error.RateLimitedException;
import com.moewadeul.common.transaction.OutsideTransaction;
import com.moewadeul.member.account.application.MemberMetrics;
import com.moewadeul.member.account.domain.Email;
import com.moewadeul.member.account.domain.Member;
import com.moewadeul.member.account.domain.MemberErrorCode;
import com.moewadeul.member.account.domain.MemberRepository;
import com.moewadeul.member.account.domain.MemberUniqueConstraintTranslator;
import com.moewadeul.member.account.domain.Nickname;
import com.moewadeul.member.account.domain.Password;
import com.moewadeul.member.signup.domain.AdminDisposableEmailDomainRepository;
import com.moewadeul.member.signup.domain.DisposableEmailDomainRepository;
import com.moewadeul.member.verification.application.EmailSendIpLimiter;
import com.moewadeul.member.verification.domain.EmailVerificationEvents;
import com.moewadeul.member.verification.domain.EmailVerificationPolicy;
import com.moewadeul.member.verification.domain.SendWindow;
import com.moewadeul.outbox.event.application.OutboxEventRecorder;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
@RequiredArgsConstructor
public class MemberSignupService {

    // CPU 2개 서버에서 BCrypt가 한꺼번에 돌면 지도 같은 다른 요청이 CPU를 기다린다. 그래서 가입은 한 번에 둘만 처리한다.
    // 줄 선 요청은 차례가 온 뒤에 IP 한도를 확인하므로, 그사이 한도가 찬 요청은 해시를 계산하지 않고 거절된다.
    static final int MAX_CONCURRENT_SIGNUPS = 2;
    private static final long PERMIT_WAIT_SECONDS = 5;

    private final Semaphore signupPermits = new Semaphore(MAX_CONCURRENT_SIGNUPS, true);

    private final MemberRepository memberRepository;
    private final DisposableEmailDomainRepository disposableEmailDomainRepository;
    private final AdminDisposableEmailDomainRepository adminDisposableEmailDomainRepository;
    private final OutboxEventRecorder outboxEventRecorder;
    private final MemberMetrics memberMetrics;
    private final EmailSendIpLimiter emailSendIpLimiter;
    private final PasswordEncoder passwordEncoder;
    private final TransactionTemplate transaction;
    private final Clock clock;

    public SignupResult signUp(SignupCommand command) {
        OutsideTransaction.require("BCrypt를 계산하는 동안 IP 잠금 행과 커넥션을 쥐지 않아야 같은 IP의 가입이 해시 시간만큼 줄 서지 않는다.");
        Password password = Password.of(command.password());
        Email email = Email.of(command.email());
        Nickname nickname = new Nickname(command.nickname());
        acquirePermit();
        try {
            SendWindow peekedByIp = emailSendIpLimiter.peekSendsByIp(command.requestIp());
            rejectDisposableDomain(email);
            rejectIfIpLimited(peekedByIp, Instant.now(clock));
            String passwordHash = passwordEncoder.encode(password.value());
            // 중복으로 거절한 가입 시도도 IP 한도에 세려면 그 기록을 커밋해야 한다.
            // 중복은 회원을 저장하기 전에만 판정하므로 커밋해도 회원이나 발송 요청이 남지 않는다.
            SignupOutcome outcome =
                    transaction.execute(status -> register(email, nickname, passwordHash, command.requestIp()));
            return switch (outcome) {
                case SignupOutcome.Registered registered -> registered.result();
                case SignupOutcome.Duplicate duplicate -> throw new BusinessException(duplicate.errorCode());
            };
        } finally {
            signupPermits.release();
        }
    }

    private SignupOutcome register(Email email, Nickname nickname, String passwordHash, String requestIp) {
        SendWindow sentByIp = emailSendIpLimiter.lockSendsByIp(requestIp);
        Instant now = Instant.now(clock);
        rejectDisposableDomain(email);
        rejectIfIpLimited(sentByIp, now);
        Optional<MemberErrorCode> duplicate = findDuplicate(email, nickname);
        if (duplicate.isPresent()) {
            emailSendIpLimiter.recordDuplicateSignup(requestIp);
            return new SignupOutcome.Duplicate(duplicate.get());
        }

        Member member = Member.register(email, passwordHash, nickname.value(), now);
        Member saved = saveOrTranslate(member);
        outboxEventRecorder.record(
                EmailVerificationEvents.EVENT_TYPE,
                EmailVerificationEvents.AGGREGATE_TYPE,
                saved.getId(),
                new EmailVerificationEvents.Payload(requestIp));
        memberMetrics.recordSignup();
        return new SignupOutcome.Registered(new SignupResult(saved.getId(), saved.getStatus()));
    }

    private void acquirePermit() {
        try {
            if (signupPermits.tryAcquire(PERMIT_WAIT_SECONDS, TimeUnit.SECONDS)) {
                return;
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        throw new BusinessException(CommonErrorCode.RESOURCE_BUSY);
    }

    private void rejectIfIpLimited(SendWindow sentByIp, Instant now) {
        Optional<Duration> blockedFor =
                EmailVerificationPolicy.ipBlockedFor(Math.toIntExact(sentByIp.count()), sentByIp.oldestSentAt(), now);
        if (blockedFor.isPresent()) {
            throw new RateLimitedException(MemberErrorCode.SIGNUP_LIMITED, blockedFor.get());
        }
    }

    private void rejectDisposableDomain(Email email) {
        List<String> candidates = email.domainCandidates();
        if (disposableEmailDomainRepository.existsByDomainIn(candidates)
                || adminDisposableEmailDomainRepository.existsByDomainIn(candidates)) {
            throw new BusinessException(MemberErrorCode.MEMBER_DISPOSABLE_EMAIL);
        }
    }

    private Optional<MemberErrorCode> findDuplicate(Email email, Nickname nickname) {
        if (memberRepository.existsByEmail(email.value())) {
            return Optional.of(MemberErrorCode.MEMBER_EMAIL_DUPLICATED);
        }
        if (memberRepository.existsByNickname(nickname)) {
            return Optional.of(MemberErrorCode.MEMBER_NICKNAME_DUPLICATED);
        }
        return Optional.empty();
    }

    private Member saveOrTranslate(Member member) {
        try {
            return memberRepository.save(member);
        } catch (DataIntegrityViolationException e) {
            throw MemberUniqueConstraintTranslator.translate(e);
        }
    }

    private sealed interface SignupOutcome {

        record Registered(SignupResult result) implements SignupOutcome {}

        record Duplicate(MemberErrorCode errorCode) implements SignupOutcome {}
    }
}
