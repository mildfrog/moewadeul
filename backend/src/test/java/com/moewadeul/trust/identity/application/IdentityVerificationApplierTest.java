package com.moewadeul.trust.identity.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.moewadeul.common.error.BusinessException;
import com.moewadeul.common.profile.Gender;
import com.moewadeul.member.withdrawal.application.MemberWithdrawalService;
import com.moewadeul.trust.identity.domain.CiHash;
import com.moewadeul.trust.identity.domain.CiHasher;
import com.moewadeul.trust.identity.domain.IdentityProviderType;
import com.moewadeul.trust.identity.domain.IdentityVerificationRepository;
import com.moewadeul.trust.identity.domain.VerifiedIdentity;
import com.moewadeul.trust.identity.infrastructure.IdentityVerificationInsertMapper;
import com.moewadeul.trust.profile.application.TrustSummaryService;
import com.moewadeul.trust.profile.domain.TrustErrorCode;
import java.time.Clock;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class IdentityVerificationApplierTest {

    private static final long MEMBER_ID = 7L;

    private final IdentityVerificationRepository repository = mock(IdentityVerificationRepository.class);
    private final IdentityVerificationInsertMapper insertMapper = mock(IdentityVerificationInsertMapper.class);
    private final CiHasher hasher = mock(CiHasher.class);
    private final IdentityVerificationApplier applier = new IdentityVerificationApplier(
            mock(MemberWithdrawalService.class),
            repository,
            insertMapper,
            hasher,
            mock(TrustSummaryService.class),
            Clock.systemUTC());

    @Test
    @DisplayName("이미 본인확인한 회원이 같은 CI로 다시 요청하면 IDENTITY_ALREADY_VERIFIED이고 저장하지 않는다")
    void alreadyVerifiedMemberWithDuplicatedCi() {
        when(hasher.hash("ci-raw")).thenReturn(new CiHash("c".repeat(64)));
        when(insertMapper.lockCiBucket(0xcccc)).thenReturn(0xcccc);
        when(repository.existsByMemberId(MEMBER_ID)).thenReturn(true);
        when(repository.existsByCiHash(any())).thenReturn(true);
        VerifiedIdentity identity = new VerifiedIdentity("ci-raw", 1995, Gender.FEMALE);

        assertThatThrownBy(() -> applier.apply(MEMBER_ID, identity, IdentityProviderType.FAKE))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(TrustErrorCode.IDENTITY_ALREADY_VERIFIED));
        verify(insertMapper, never()).insert(any());
    }
}
