package com.moewadeul.member.signup.application;

import com.moewadeul.common.error.BusinessException;
import com.moewadeul.common.error.RateLimitedException;
import com.moewadeul.member.account.application.MemberMetrics;
import com.moewadeul.member.account.domain.Email;
import com.moewadeul.member.account.domain.Member;
import com.moewadeul.member.account.domain.MemberErrorCode;
import com.moewadeul.member.account.domain.MemberRepository;
import com.moewadeul.member.account.domain.MemberUniqueConstraintTranslator;
import com.moewadeul.member.account.domain.Nickname;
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
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class MemberSignupApplier {

    private final MemberRepository memberRepository;
    private final DisposableEmailDomainRepository disposableEmailDomainRepository;
    private final AdminDisposableEmailDomainRepository adminDisposableEmailDomainRepository;
    private final Clock clock;
    private final OutboxEventRecorder outboxEventRecorder;
    private final MemberMetrics memberMetrics;
    private final EmailSendIpLimiter emailSendIpLimiter;

    void rejectBeforeHashing(Email email, SendWindow sentByIp) {
        rejectDisposableDomain(email);
        rejectIfIpLimited(sentByIp, Instant.now(clock));
    }

    // 중복으로 거절한 가입 시도도 IP 한도에 세려면 그 기록을 커밋해야 한다.
    // 중복 예외는 회원을 저장하기 전에만 던지므로 롤백하지 않아도 회원이나 발송 요청이 남지 않는다.
    @Transactional(noRollbackFor = DuplicateSignupException.class)
    SignupResult signUp(Email email, Nickname nickname, String passwordHash, String requestIp) {
        SendWindow sentByIp = emailSendIpLimiter.lockSendsByIp(requestIp);
        Instant now = Instant.now(clock);
        rejectDisposableDomain(email);
        rejectIfIpLimited(sentByIp, now);
        rejectDuplicates(email, nickname, requestIp);

        Member member = Member.register(email, passwordHash, nickname.value(), now);
        Member saved = saveOrTranslate(member);
        outboxEventRecorder.record(
                EmailVerificationEvents.EVENT_TYPE,
                EmailVerificationEvents.AGGREGATE_TYPE,
                saved.getId(),
                new EmailVerificationEvents.Payload(requestIp));
        memberMetrics.recordSignup();
        return new SignupResult(saved.getId(), saved.getStatus());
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

    private void rejectDuplicates(Email email, Nickname nickname, String requestIp) {
        if (memberRepository.existsByEmail(email.value())) {
            throw duplicateRecorded(MemberErrorCode.MEMBER_EMAIL_DUPLICATED, requestIp);
        }
        if (memberRepository.existsByNickname(nickname)) {
            throw duplicateRecorded(MemberErrorCode.MEMBER_NICKNAME_DUPLICATED, requestIp);
        }
    }

    private DuplicateSignupException duplicateRecorded(MemberErrorCode errorCode, String requestIp) {
        emailSendIpLimiter.recordDuplicateSignup(requestIp);
        return new DuplicateSignupException(errorCode);
    }

    private Member saveOrTranslate(Member member) {
        try {
            return memberRepository.save(member);
        } catch (DataIntegrityViolationException e) {
            throw MemberUniqueConstraintTranslator.translate(e);
        }
    }

    private static final class DuplicateSignupException extends BusinessException {

        private DuplicateSignupException(MemberErrorCode errorCode) {
            super(errorCode);
        }
    }
}
