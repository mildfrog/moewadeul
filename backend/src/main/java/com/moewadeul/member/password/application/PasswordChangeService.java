package com.moewadeul.member.password.application;

import static com.moewadeul.member.account.domain.MemberGuards.memberNotFound;

import com.moewadeul.common.error.BusinessException;
import com.moewadeul.common.transaction.OutsideTransaction;
import com.moewadeul.member.account.application.MemberSessionCleanup;
import com.moewadeul.member.account.domain.Member;
import com.moewadeul.member.account.domain.MemberErrorCode;
import com.moewadeul.member.account.domain.MemberRepository;
import com.moewadeul.member.account.domain.Password;
import com.moewadeul.member.login.application.LoginAttemptService;
import com.moewadeul.member.password.infrastructure.PasswordResetTokenMapper;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Slf4j
@Service
@RequiredArgsConstructor
public class PasswordChangeService {

    private final MemberRepository memberRepository;
    private final LoginAttemptService loginAttemptService;
    private final PasswordEncoder passwordEncoder;
    private final PasswordResetTokenMapper passwordResetTokenMapper;
    private final TransactionTemplate transaction;
    private final Clock clock;
    private final MemberSessionCleanup memberSessionCleanup;

    public Instant change(PasswordChangeCommand command) {
        OutsideTransaction.require("트랜잭션 안이면 틀린 비밀번호 기록이 예외와 함께 롤백되고, 세션은 변경이 커밋된 뒤에 지워야 한다.");
        Member member = findChangeableMember(command.memberId());
        loginAttemptService.rejectIfLocked(member.getId(), member.getEmail(), command.ip());
        verifyCurrentPassword(member, command);
        Password newPassword = Password.of(command.newPassword());
        if (passwordEncoder.matches(newPassword.value(), member.getPasswordHash())) {
            throw new BusinessException(MemberErrorCode.MEMBER_PASSWORD_UNCHANGED);
        }
        String newPasswordHash = passwordEncoder.encode(newPassword.value());
        Instant passwordChangedAt =
                transaction.execute(status -> changeLocked(member.getId(), member.getPasswordHash(), newPasswordHash));
        memberSessionCleanup.invalidateOthersAfterCommit(member.getId(), command.currentSessionId());
        log.info("password changed memberId={}", member.getId());
        return passwordChangedAt;
    }

    private Member findChangeableMember(long memberId) {
        return memberRepository
                .findById(memberId)
                .filter(Member::canAuthenticateWithPassword)
                .orElseThrow(() -> new BusinessException(MemberErrorCode.MEMBER_CURRENT_PASSWORD_MISMATCH));
    }

    private void verifyCurrentPassword(Member member, PasswordChangeCommand command) {
        boolean matched = passwordEncoder.matches(command.currentPassword(), member.getPasswordHash());
        loginAttemptService.recordAttemptUnderEmailLock(member.getId(), member.getEmail(), command.ip(), matched);
        if (!matched) {
            throw new BusinessException(MemberErrorCode.MEMBER_CURRENT_PASSWORD_MISMATCH);
        }
    }

    private Instant changeLocked(long memberId, String verifiedPasswordHash, String newPasswordHash) {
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
