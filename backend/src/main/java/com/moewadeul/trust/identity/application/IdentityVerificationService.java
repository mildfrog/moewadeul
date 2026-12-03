package com.moewadeul.trust.identity.application;

import com.moewadeul.common.error.BusinessException;
import com.moewadeul.common.error.CommonErrorCode;
import com.moewadeul.common.profile.TrustLevel;
import com.moewadeul.common.time.KoreaTime;
import com.moewadeul.common.transaction.OutsideTransaction;
import com.moewadeul.member.withdrawal.application.MemberWithdrawalService;
import com.moewadeul.trust.identity.domain.CiHash;
import com.moewadeul.trust.identity.domain.CiHasher;
import com.moewadeul.trust.identity.domain.IdentityClaim;
import com.moewadeul.trust.identity.domain.IdentityErrorCode;
import com.moewadeul.trust.identity.domain.IdentityProvider;
import com.moewadeul.trust.identity.domain.IdentityProviderType;
import com.moewadeul.trust.identity.domain.IdentityVerification;
import com.moewadeul.trust.identity.domain.IdentityVerificationRepository;
import com.moewadeul.trust.identity.domain.TrustLevelJudge;
import com.moewadeul.trust.identity.domain.VerifiedIdentity;
import com.moewadeul.trust.identity.infrastructure.IdentityVerificationInsertMapper;
import java.time.Clock;
import java.time.Instant;
import java.time.Year;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 이 클래스에는 {@code @Transactional}을 두지 않는다. 본인확인 업체 응답을 기다리는 동안 DB 커넥션을 쥐지 않고, 잠금 실패로 롤백된 트랜잭션을 밖에서 최대
 * {@value #MAX_ATTEMPTS}번까지 다시 실행하려는 것이다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class IdentityVerificationService {

    private static final int MIN_BIRTH_YEAR = 1900;

    private static final int MAX_ATTEMPTS = 3;

    private static final int CI_BUCKET_HEX_DIGITS = 4;

    private final MemberWithdrawalService memberWithdrawalService;
    private final IdentityVerificationInsertMapper identityVerificationInsertMapper;
    private final CiHasher ciHasher;
    private final TrustLevelJudge trustLevelJudge;
    private final TransactionTemplate transaction;
    private final IdentityVerificationRepository identityVerificationRepository;
    private final ObjectProvider<IdentityProvider> identityProviders;
    private final Clock clock;

    public IdentityVerificationResult verify(long memberId, IdentityVerifyCommand command) {
        OutsideTransaction.require("본인확인 업체 응답을 기다리는 동안 DB 커넥션을 쥐면 안 된다.");
        IdentityProvider identityProvider = identityProviders.getIfAvailable();
        if (identityProvider == null) {
            throw new BusinessException(IdentityErrorCode.IDENTITY_UNAVAILABLE);
        }
        requireBirthYearInRange(command.birthYear(), Year.from(clock.instant().atZone(KoreaTime.ZONE)));
        if (identityVerificationRepository.existsByMemberId(memberId)) {
            throw new BusinessException(IdentityErrorCode.IDENTITY_ALREADY_VERIFIED);
        }
        VerifiedIdentity identity = identityProvider.verify(
                new IdentityClaim(command.birthYear(), command.gender(), command.demoIdentityKey()));
        for (int attempt = 1; ; attempt++) {
            try {
                return transaction.execute(status -> insertVerified(memberId, identity, identityProvider.type()));
            } catch (PessimisticLockingFailureException e) {
                if (attempt >= MAX_ATTEMPTS) {
                    throw e;
                }
                log.warn("identity verification lock failure, retrying memberId={} attempt={}", memberId, attempt);
            }
        }
    }

    // 회원 행과 CI 칸 행을 이 순서로 배타 잠금해서 같은 회원, 같은 CI의 요청을 INSERT 전에 한 줄로 세운다.
    // 유니크 검사의 간격 잠금끼리 서로를 기다리는 교착 상태를 피하려는 것이다. 존재 확인은 두 잠금 뒤에 읽어야 앞선 요청의 커밋이 스냅숏에 보인다.
    private IdentityVerificationResult insertVerified(
            long memberId, VerifiedIdentity identity, IdentityProviderType providerType) {
        memberWithdrawalService.lockUnlessWithdrawn(memberId);
        CiHash ciHash = ciHasher.hash(identity.ci());
        lockCiBucket(ciHash);
        if (identityVerificationRepository.existsByMemberId(memberId)) {
            throw new BusinessException(IdentityErrorCode.IDENTITY_ALREADY_VERIFIED);
        }
        if (identityVerificationRepository.existsByCiHash(ciHash)) {
            throw new BusinessException(IdentityErrorCode.IDENTITY_CI_DUPLICATED);
        }
        Instant now = clock.instant();
        identityVerificationInsertMapper.insert(
                IdentityVerification.verify(memberId, identity, ciHash, providerType, now));
        IdentityVerification saved =
                identityVerificationRepository.findByMemberId(memberId).orElseThrow();
        TrustLevel trustLevel = trustLevelJudge.judgeAfterVerification(saved, memberId, now);
        return new IdentityVerificationResult(true, saved.isAdult(Year.from(now.atZone(KoreaTime.ZONE))), trustLevel);
    }

    private void lockCiBucket(CiHash ciHash) {
        int bucket = Integer.parseInt(ciHash.value().substring(0, CI_BUCKET_HEX_DIGITS), 16);
        if (identityVerificationInsertMapper.lockCiBucket(bucket) == null) {
            throw new IllegalStateException("identity_ci_lock에 칸 " + bucket + "이 없다");
        }
    }

    private static void requireBirthYearInRange(int birthYear, Year currentYear) {
        if (birthYear < MIN_BIRTH_YEAR || birthYear > currentYear.getValue()) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT, "출생연도는 " + MIN_BIRTH_YEAR + "년부터 올해까지여야 해요.");
        }
    }
}
