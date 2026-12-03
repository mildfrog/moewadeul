package com.moewadeul.trust.identity.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.moewadeul.common.error.BusinessException;
import com.moewadeul.common.error.CommonErrorCode;
import com.moewadeul.common.profile.Gender;
import com.moewadeul.common.profile.TrustLevel;
import com.moewadeul.common.testsupport.MutableClock;
import com.moewadeul.member.withdrawal.application.MemberWithdrawalService;
import com.moewadeul.trust.identity.domain.CiHash;
import com.moewadeul.trust.identity.domain.CiHasher;
import com.moewadeul.trust.identity.domain.IdentityErrorCode;
import com.moewadeul.trust.identity.domain.IdentityProvider;
import com.moewadeul.trust.identity.domain.IdentityProviderType;
import com.moewadeul.trust.identity.domain.IdentityVerification;
import com.moewadeul.trust.identity.domain.IdentityVerificationRepository;
import com.moewadeul.trust.identity.domain.VerifiedIdentity;
import com.moewadeul.trust.identity.infrastructure.IdentityVerificationInsertMapper;
import com.moewadeul.trust.profile.infrastructure.TrustRecordFixture;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.dao.DeadlockLoserDataAccessException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

class IdentityVerificationServiceTest {

    private static final long MEMBER_ID = 7L;
    private static final CiHash CI_HASH = new CiHash("c".repeat(64));
    private static final VerifiedIdentity IDENTITY = new VerifiedIdentity("ci-raw", 1995, Gender.FEMALE);

    private final IdentityVerificationRepository repository = mock(IdentityVerificationRepository.class);
    private final IdentityVerificationInsertMapper insertMapper = mock(IdentityVerificationInsertMapper.class);
    private final IdentityProvider provider = mock(IdentityProvider.class);
    private final CiHasher hasher = mock(CiHasher.class);
    private final MemberWithdrawalService memberWithdrawalService = mock(MemberWithdrawalService.class);

    @Test
    @DisplayName("[ID-03] 한국 시각 2025-12-31 23:59:59에는 2007년생이 미성년이고, 2026-01-01 0시에는 성인이다")
    void adultJudgementFollowsKoreaYear() {
        // given
        stubSuccess(2007);

        // when
        IdentityVerificationResult beforeNewYear =
                serviceAt("2025-12-31T14:59:59Z").verify(MEMBER_ID, command(2007));
        IdentityVerificationResult afterNewYear =
                serviceAt("2025-12-31T15:00:00Z").verify(MEMBER_ID, command(2007));

        // then
        assertThat(beforeNewYear).isEqualTo(new IdentityVerificationResult(true, false, TrustLevel.EMAIL_VERIFIED));
        assertThat(afterNewYear).isEqualTo(new IdentityVerificationResult(true, true, TrustLevel.IDENTITY_VERIFIED));
    }

    @Test
    @DisplayName("[ID-01] 출생연도가 1900년보다 이르거나 올해(한국 시각)보다 늦으면 INVALID_INPUT이고 저장하지 않는다")
    void rejectsOutOfRangeBirthYear() {
        IdentityVerificationService service = serviceAt("2026-10-05T03:00:00Z");

        assertThatThrownBy(() -> service.verify(MEMBER_ID, command(1899)))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(CommonErrorCode.INVALID_INPUT));
        assertThatThrownBy(() -> service.verify(MEMBER_ID, command(2027)))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(CommonErrorCode.INVALID_INPUT));
        verify(insertMapper, never()).insert(any());
    }

    @Test
    @DisplayName("[ID-04] 이미 본인확인한 회원이면 CI가 중복이어도 IDENTITY_ALREADY_VERIFIED가 먼저다")
    void alreadyVerifiedBeatsCiDuplicated() {
        when(repository.existsByMemberId(MEMBER_ID)).thenReturn(true);
        when(repository.existsByCiHash(any())).thenReturn(true);

        assertThatThrownBy(() -> serviceAt("2026-10-05T03:00:00Z").verify(MEMBER_ID, command(1995)))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(IdentityErrorCode.IDENTITY_ALREADY_VERIFIED));
        verify(provider, never()).verify(any());
    }

    @Test
    @DisplayName("[ID-04] 같은 CI로 본인확인한 다른 계정이 있으면 IDENTITY_CI_DUPLICATED이고 저장하지 않는다")
    void duplicatedCiIsRejected() {
        stubSuccess(1995);
        when(repository.existsByCiHash(CI_HASH)).thenReturn(true);

        assertThatThrownBy(() -> serviceAt("2026-10-05T03:00:00Z").verify(MEMBER_ID, command(1995)))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(IdentityErrorCode.IDENTITY_CI_DUPLICATED));
        verify(insertMapper, never()).insert(any());
    }

    @Test
    @DisplayName(
            "[ID-04] 저장하다 DB 교착 상태로 두 번 연달아 롤백돼도 본인확인 업체는 한 번만 부르고, 세 번째 실행의 사전 조회가 찾은 중복을 IDENTITY_CI_DUPLICATED로 거부한다")
    void retriesAfterRepeatedDeadlockAndRejectsDuplicate() {
        // given
        stubProvider();
        stubLockFailures(2);
        when(repository.existsByCiHash(CI_HASH)).thenReturn(true);

        // when, then
        assertThatThrownBy(() -> serviceAt("2026-10-05T03:00:00Z").verify(MEMBER_ID, command(1995)))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(IdentityErrorCode.IDENTITY_CI_DUPLICATED));
        verify(memberWithdrawalService, times(3)).lockUnlessWithdrawn(MEMBER_ID);
        verify(provider, times(1)).verify(any());
    }

    @Test
    @DisplayName("[ID-04] 세 번 모두 잠금을 얻지 못하면 더 시도하지 않고 그 예외를 던진다")
    void givesUpAfterThirdLockFailure() {
        // given
        stubProvider();
        stubLockFailures(3);

        // when, then
        assertThatThrownBy(() -> serviceAt("2026-10-05T03:00:00Z").verify(MEMBER_ID, command(1995)))
                .isInstanceOf(DeadlockLoserDataAccessException.class);
        verify(memberWithdrawalService, times(3)).lockUnlessWithdrawn(MEMBER_ID);
        verify(provider, times(1)).verify(any());
    }

    @Test
    @DisplayName("[ID-04] 교착 상태가 아닌 오류는 다시 실행하지 않는다")
    void doesNotRetryOtherFailures() {
        // given
        stubProvider();
        doThrow(new BusinessException(IdentityErrorCode.IDENTITY_ALREADY_VERIFIED))
                .when(memberWithdrawalService)
                .lockUnlessWithdrawn(MEMBER_ID);

        // when, then
        assertThatThrownBy(() -> serviceAt("2026-10-05T03:00:00Z").verify(MEMBER_ID, command(1995)))
                .isInstanceOf(BusinessException.class);
        verify(memberWithdrawalService, times(1)).lockUnlessWithdrawn(MEMBER_ID);
    }

    @Test
    @DisplayName("이미 본인확인한 회원이 같은 CI로 다시 요청하면 IDENTITY_ALREADY_VERIFIED이고 저장하지 않는다")
    void alreadyVerifiedMemberWithDuplicatedCi() {
        stubProvider();
        when(repository.existsByMemberId(MEMBER_ID)).thenReturn(false, true);
        when(repository.existsByCiHash(any())).thenReturn(true);

        assertThatThrownBy(() -> serviceAt("2026-10-05T03:00:00Z").verify(MEMBER_ID, command(1995)))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(IdentityErrorCode.IDENTITY_ALREADY_VERIFIED));
        verify(insertMapper, never()).insert(any());
    }

    @Test
    @DisplayName("트랜잭션 안에서 부르면 본인확인 업체를 부르지 않고 거부한다")
    void refusesInsideTransaction() {
        TransactionSynchronizationManager.setActualTransactionActive(true);
        try {
            assertThatThrownBy(() -> serviceAt("2026-10-05T03:00:00Z").verify(MEMBER_ID, command(1995)))
                    .isInstanceOf(IllegalStateException.class);
        } finally {
            TransactionSynchronizationManager.setActualTransactionActive(false);
        }
        verify(provider, never()).verify(any());
    }

    private void stubSuccess(int birthYear) {
        when(provider.verify(any())).thenReturn(new VerifiedIdentity("ci-raw", birthYear, Gender.FEMALE));
        when(provider.type()).thenReturn(IdentityProviderType.FAKE);
        when(hasher.hash("ci-raw")).thenReturn(CI_HASH);
        when(insertMapper.lockCiBucket(anyInt())).thenAnswer(call -> call.getArgument(0));
        doAnswer(call -> {
                    when(repository.findByMemberId(MEMBER_ID)).thenReturn(Optional.of(call.getArgument(0)));
                    return null;
                })
                .when(insertMapper)
                .insert(any(IdentityVerification.class));
    }

    private IdentityVerificationService serviceAt(String instant) {
        MutableClock clock = MutableClock.at(Instant.parse(instant));
        return new IdentityVerificationService(
                memberWithdrawalService,
                insertMapper,
                hasher,
                TrustRecordFixture.summaryWithoutCompanionRecord(repository, clock),
                new TransactionTemplate(mock(PlatformTransactionManager.class)),
                repository,
                new StaticListableBeanFactory(Map.of("provider", provider)).getBeanProvider(IdentityProvider.class),
                clock);
    }

    private void stubProvider() {
        when(provider.verify(any())).thenReturn(IDENTITY);
        when(provider.type()).thenReturn(IdentityProviderType.FAKE);
        when(hasher.hash("ci-raw")).thenReturn(CI_HASH);
        when(insertMapper.lockCiBucket(anyInt())).thenAnswer(call -> call.getArgument(0));
    }

    private void stubLockFailures(int count) {
        DeadlockLoserDataAccessException deadlock =
                new DeadlockLoserDataAccessException("Deadlock found when trying to get lock", null);
        var stubber = doThrow(deadlock);
        for (int i = 1; i < count; i++) {
            stubber = stubber.doThrow(deadlock);
        }
        stubber.doNothing().when(memberWithdrawalService).lockUnlessWithdrawn(MEMBER_ID);
    }

    private static IdentityVerifyCommand command(int birthYear) {
        return new IdentityVerifyCommand(birthYear, Gender.FEMALE, "demo-1");
    }
}
