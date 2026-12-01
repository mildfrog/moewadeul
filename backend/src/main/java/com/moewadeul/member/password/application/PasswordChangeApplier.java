package com.moewadeul.member.password.application;

import static com.moewadeul.member.account.domain.MemberGuards.memberNotFound;

import com.moewadeul.common.error.BusinessException;
import com.moewadeul.member.account.application.MemberSessionCleanup;
import com.moewadeul.member.account.domain.Member;
import com.moewadeul.member.account.domain.MemberErrorCode;
import com.moewadeul.member.account.domain.MemberRepository;
import com.moewadeul.member.password.infrastructure.PasswordResetTokenMapper;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class PasswordChangeApplier {

    private final MemberRepository memberRepository;
    private final PasswordResetTokenMapper passwordResetTokenMapper;
    private final MemberSessionCleanup memberSessionCleanup;
    private final Clock clock;

    @Transactional
    Instant apply(long memberId, String verifiedPasswordHash, String newPasswordHash) {
        // 세션에 적는 값이 DATETIME(6) 행에서 다시 읽은 값과 같아야 해서 마이크로초로 맞춘다.
        Instant now = Instant.now(clock).truncatedTo(ChronoUnit.MICROS);
        Member member = memberRepository.findByIdForUpdate(memberId).orElseThrow(() -> memberNotFound(memberId));
        if (!Objects.equals(member.getPasswordHash(), verifiedPasswordHash)) {
            throw new BusinessException(MemberErrorCode.MEMBER_CURRENT_PASSWORD_MISMATCH);
        }
        member.changePassword(newPasswordHash, now);
        passwordResetTokenMapper.invalidateUnusedTokens(memberId, now);
        memberSessionCleanup.recordInTransaction(memberId);
        return now;
    }
}
