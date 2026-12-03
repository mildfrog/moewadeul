package com.moewadeul.member.withdrawal.application;

import com.moewadeul.common.error.BusinessException;
import com.moewadeul.common.error.CommonErrorCode;
import com.moewadeul.common.transaction.OutsideTransaction;
import com.moewadeul.member.account.application.MemberSessionCleanup;
import com.moewadeul.member.account.domain.Member;
import com.moewadeul.member.account.domain.MemberErrorCode;
import com.moewadeul.member.account.domain.MemberRepository;
import com.moewadeul.member.login.application.LoginAttemptService;
import com.moewadeul.member.password.infrastructure.PasswordResetTokenMapper;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.modulith.NamedInterface;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@NamedInterface(name = "api", propagate = false)
public class MemberWithdrawalService {

    private final MemberRepository memberRepository;
    private final LoginAttemptService loginAttemptService;
    private final PasswordEncoder passwordEncoder;
    private final PasswordResetTokenMapper passwordResetTokenMapper;
    private final MemberSessionCleanup memberSessionCleanup;
    private final Clock clock;

    public void verifyPasswordUnlessWithdrawn(long memberId, String password, String ip) {
        OutsideTransaction.require("트랜잭션 안이면 틀린 비밀번호 기록이 예외와 함께 롤백되어 로그인 잠금이 걸리지 않는다.");
        Member member = memberRepository
                .findById(memberId)
                .orElseThrow(() -> new BusinessException(MemberErrorCode.LOGIN_FAILED));
        if (member.isWithdrawn()) {
            return;
        }
        if (!member.canAuthenticateWithPassword()) {
            throw new BusinessException(MemberErrorCode.LOGIN_FAILED);
        }
        loginAttemptService.rejectIfLocked(member.getId(), member.getEmail(), ip);
        boolean matched = passwordEncoder.matches(password, member.getPasswordHash());
        loginAttemptService.recordAttemptUnderEmailLock(member.getId(), member.getEmail(), ip, matched);
        if (!matched) {
            throw new BusinessException(MemberErrorCode.LOGIN_FAILED);
        }
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public boolean lockAndWithdraw(long memberId) {
        Member member = memberRepository
                .findByIdForUpdate(memberId)
                .orElseThrow(() -> new BusinessException(MemberErrorCode.LOGIN_FAILED));
        if (member.isWithdrawn()) {
            return false;
        }
        Instant now = clock.instant();
        member.withdraw(now);
        passwordResetTokenMapper.invalidateUnusedTokens(memberId, now);
        memberSessionCleanup.recordInTransaction(memberId);
        return true;
    }

    // 탈퇴가 쥐는 회원 행을 배타 잠금으로 읽는다. 탈퇴 트랜잭션이 커밋되기 전에 들어온 쓰기는 탈퇴가 끝날 때까지 기다린 뒤 거절되어 탈퇴 정리를 비켜 가지 못하고, 같은 회원의 쓰기끼리도 한 줄로 선다.
    @Transactional(propagation = Propagation.MANDATORY)
    public void lockUnlessWithdrawn(long memberId) {
        memberRepository
                .findByIdForUpdate(memberId)
                .filter(member -> !member.isWithdrawn())
                .orElseThrow(() -> new BusinessException(CommonErrorCode.AUTHENTICATION_REQUIRED));
    }

    @Transactional(readOnly = true)
    public Optional<Instant> findWithdrawnAt(long memberId) {
        return memberRepository.findById(memberId).filter(Member::isWithdrawn).map(Member::getWithdrawnAt);
    }
}
