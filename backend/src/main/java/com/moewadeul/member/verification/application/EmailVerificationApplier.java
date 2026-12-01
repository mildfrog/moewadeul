package com.moewadeul.member.verification.application;

import com.moewadeul.common.error.BusinessException;
import com.moewadeul.member.account.domain.MemberErrorCode;
import com.moewadeul.member.verification.domain.EmailVerificationPolicy;
import com.moewadeul.member.verification.infrastructure.EmailVerificationMapper;
import com.moewadeul.member.verification.infrastructure.MemberActivationMapper;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
class EmailVerificationApplier {

    private final EmailVerificationMapper emailVerificationMapper;
    private final MemberActivationMapper memberActivationMapper;

    @Transactional
    void activate(long verificationId, long memberId, Instant now) {
        if (emailVerificationMapper.markVerified(verificationId, EmailVerificationPolicy.MAX_ATTEMPTS, now) == 0) {
            throw new BusinessException(MemberErrorCode.EMAIL_ALREADY_VERIFIED);
        }
        if (memberActivationMapper.activate(memberId, now) == 0) {
            throw new BusinessException(MemberErrorCode.EMAIL_ALREADY_VERIFIED);
        }
    }

    boolean countWrongAttempt(long verificationId, Instant now) {
        return emailVerificationMapper.incrementAttempt(verificationId, EmailVerificationPolicy.MAX_ATTEMPTS, now) > 0;
    }
}
