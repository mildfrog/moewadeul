package com.moewadeul.member.password.application;

import static com.moewadeul.member.account.domain.MemberGuards.memberNotFound;

import com.moewadeul.common.error.BusinessException;
import com.moewadeul.common.transaction.OutsideTransaction;
import com.moewadeul.member.account.application.MemberSessionCleanup;
import com.moewadeul.member.account.domain.Member;
import com.moewadeul.member.account.domain.MemberErrorCode;
import com.moewadeul.member.account.domain.MemberRepository;
import com.moewadeul.member.account.domain.Password;
import com.moewadeul.member.password.domain.PasswordResetToken;
import com.moewadeul.member.password.domain.PasswordResetTokenRepository;
import com.moewadeul.member.password.domain.ResetToken;
import com.moewadeul.member.password.infrastructure.PasswordResetTokenMapper;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Slf4j
@Service
@RequiredArgsConstructor
public class PasswordResetConfirmService {

    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final PasswordResetTokenMapper passwordResetTokenMapper;
    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;
    private final MemberSessionCleanup memberSessionCleanup;
    private final TransactionTemplate transaction;
    private final Clock clock;

    public void confirm(String rawToken, String newPassword) {
        OutsideTransaction.require("비밀번호 변경이 커밋된 뒤에 세션을 지워야 한다.");
        long memberId = transaction.execute(status -> resetPassword(rawToken, newPassword));
        memberSessionCleanup.invalidateAfterCommit(memberId);
        log.info("password reset memberId={}", memberId);
    }

    private long resetPassword(String rawToken, String newPassword) {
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
                .orElseThrow(PasswordResetConfirmService::invalidToken);
    }

    private static BusinessException invalidToken() {
        return new BusinessException(MemberErrorCode.PASSWORD_RESET_TOKEN_INVALID);
    }
}
