package com.moewadeul.member.password;

import static com.moewadeul.member.account.MemberGuards.memberNotFound;

import com.moewadeul.common.error.BusinessException;
import com.moewadeul.member.account.Member;
import com.moewadeul.member.account.MemberErrorCode;
import com.moewadeul.member.account.MemberRepository;
import com.moewadeul.member.account.MemberSessionCleanup;
import com.moewadeul.member.account.Password;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class PasswordResetApplier {

    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final PasswordResetTokenMapper passwordResetTokenMapper;
    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;
    private final MemberSessionCleanup memberSessionCleanup;
    private final Clock clock;

    @Transactional
    long apply(String rawToken, String newPassword) {
        Instant now = Instant.now(clock);
        PasswordResetToken token = findUsableToken(rawToken, now);
        long memberId = token.getMemberId();
        Member member = memberRepository.findByIdForUpdate(memberId).orElseThrow(() -> memberNotFound(memberId));
        if (member.isWithdrawn()) {
            throw invalidToken();
        }
        Password password = Password.of(newPassword);
        if (passwordResetTokenMapper.markUsed(token.getId(), now) == 0) {
            throw invalidToken();
        }
        member.changePassword(passwordEncoder.encode(password.value()), now);
        passwordResetTokenMapper.invalidateUnusedTokens(memberId, now);
        memberSessionCleanup.recordInTransaction(memberId);
        return memberId;
    }

    private PasswordResetToken findUsableToken(String rawToken, Instant now) {
        if (!ResetToken.isWellFormed(rawToken)) {
            throw invalidToken();
        }
        return passwordResetTokenRepository
                .findByTokenHash(ResetToken.hash(rawToken))
                .filter(found -> found.isUsable(now))
                .orElseThrow(PasswordResetApplier::invalidToken);
    }

    private static BusinessException invalidToken() {
        return new BusinessException(MemberErrorCode.PASSWORD_RESET_TOKEN_INVALID);
    }
}
