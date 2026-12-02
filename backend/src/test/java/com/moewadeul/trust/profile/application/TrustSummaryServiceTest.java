package com.moewadeul.trust.profile.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.moewadeul.common.error.BusinessException;
import com.moewadeul.common.profile.AgeGroup;
import com.moewadeul.common.profile.Gender;
import com.moewadeul.common.profile.TrustLevel;
import com.moewadeul.common.testsupport.MutableClock;
import com.moewadeul.trust.companion.domain.CompanionReviewTag;
import com.moewadeul.trust.identity.domain.IdentityRecordFixture;
import com.moewadeul.trust.identity.domain.IdentityVerification;
import com.moewadeul.trust.identity.domain.IdentityVerificationRepository;
import com.moewadeul.trust.profile.domain.TrustDetail;
import com.moewadeul.trust.profile.domain.TrustErrorCode;
import com.moewadeul.trust.profile.infrastructure.TagCountRow;
import com.moewadeul.trust.profile.infrastructure.TrustRecordMapper;
import com.moewadeul.trust.profile.infrastructure.TrustRecordRow;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class TrustSummaryServiceTest {

    private static final long MEMBER_ID = 7L;

    private static final Instant NOW = Instant.parse("2026-10-05T03:00:00Z");
    private static final TrustRecordRow NO_RECORD = new TrustRecordRow(0, 0, 0, 0, false);

    private final IdentityVerificationRepository repository = mock(IdentityVerificationRepository.class);
    private final TrustRecordMapper recordMapper = mock(TrustRecordMapper.class);

    @Test
    @DisplayName("본인확인 기록이 없으면 본인확인 전, 신뢰 단계 0이고 동행 기록을 조회하지 않는다")
    void withoutRecordIsLevelZero() {
        when(repository.findByMemberId(MEMBER_ID)).thenReturn(Optional.empty());

        TrustSummary summary = serviceAt("2026-10-05T03:00:00Z").summarize(MEMBER_ID);

        assertThat(summary).isEqualTo(new TrustSummary(false, TrustLevel.EMAIL_VERIFIED));
        verifyNoInteractions(recordMapper);
    }

    @Test
    @DisplayName("[TR-01] 본인확인한 미성년은 단계 0이고 동행 기록을 조회하지 않는다")
    void minorDoesNotQueryCompanionRecord() {
        when(repository.findByMemberId(MEMBER_ID)).thenReturn(Optional.of(recordBornIn(2008)));

        TrustSummary summary = serviceAt("2026-10-05T03:00:00Z").summarize(MEMBER_ID);

        assertThat(summary).isEqualTo(new TrustSummary(true, TrustLevel.EMAIL_VERIFIED));
        verifyNoInteractions(recordMapper);
    }

    @Test
    @DisplayName("[TR-01][BC-21] 본인확인한 성인이 동행 기록으로 단계 2 조건을 채우면 단계 2다")
    void adultMeetingConditionIsLevelTwo() {
        when(repository.findByMemberId(MEMBER_ID)).thenReturn(Optional.of(recordBornIn(2007)));
        stubRecord(new TrustRecordRow(3, 5, 4, 2, false));

        assertThat(serviceAt("2026-10-05T03:00:00Z").summarize(MEMBER_ID))
                .isEqualTo(new TrustSummary(true, TrustLevel.TRUSTED));

        stubRecord(new TrustRecordRow(3, 5, 4, 3, false));
        assertThat(serviceAt("2026-10-05T03:00:00Z").summarize(MEMBER_ID))
                .isEqualTo(new TrustSummary(true, TrustLevel.IDENTITY_VERIFIED));
    }

    @Test
    @DisplayName("[TR-01][SN-10] 최근 180일 안에 확정 제재가 있으면 다른 조건을 채워도 단계 1이다")
    void recentSanctionKeepsLevelOne() {
        when(repository.findByMemberId(MEMBER_ID)).thenReturn(Optional.of(recordBornIn(2007)));
        stubRecord(new TrustRecordRow(3, 5, 4, 0, true));

        assertThat(serviceAt("2026-10-05T03:00:00Z").summarize(MEMBER_ID))
                .isEqualTo(new TrustSummary(true, TrustLevel.IDENTITY_VERIFIED));
    }

    @Test
    @DisplayName("[TR-01][RV-03] 기록 조회는 지금 - 14일을 공개 기준으로, 지금 - 180일을 임박 탈퇴 기준으로 넘긴다")
    void passesCutoffsToMapper() {
        when(repository.findByMemberId(MEMBER_ID)).thenReturn(Optional.of(recordBornIn(2007)));
        stubRecord(NO_RECORD);

        serviceAt("2026-10-05T03:00:00Z").summarize(MEMBER_ID);

        verify(recordMapper)
                .selectCompanionRecord(MEMBER_ID, NOW.minus(Duration.ofDays(14)), NOW.minus(Duration.ofDays(180)));
    }

    @Test
    @DisplayName("[ID-03] 본인확인을 마친 성인은 신뢰 단계 1이고, 미성년은 본인확인은 마쳤어도 단계 0이다")
    void adultIsLevelOneAndMinorIsLevelZero() {
        stubRecord(NO_RECORD);
        when(repository.findByMemberId(MEMBER_ID)).thenReturn(Optional.of(recordBornIn(2007)));
        TrustSummaryService service = serviceAt("2026-10-05T03:00:00Z");
        assertThat(service.summarize(MEMBER_ID)).isEqualTo(new TrustSummary(true, TrustLevel.IDENTITY_VERIFIED));

        when(repository.findByMemberId(MEMBER_ID)).thenReturn(Optional.of(recordBornIn(2008)));
        assertThat(service.summarize(MEMBER_ID)).isEqualTo(new TrustSummary(true, TrustLevel.EMAIL_VERIFIED));
    }

    @Test
    @DisplayName("[ID-03] 한국 시각으로 해가 바뀌는 순간(UTC 12월 31일 15시)에 2008년생이 성인이 된다")
    void yearBoundaryFollowsKoreaTime() {
        stubRecord(NO_RECORD);
        when(repository.findByMemberId(MEMBER_ID)).thenReturn(Optional.of(recordBornIn(2007)));
        assertThat(serviceAt("2025-12-31T14:59:59Z").summarize(MEMBER_ID))
                .isEqualTo(new TrustSummary(true, TrustLevel.EMAIL_VERIFIED));
        assertThat(serviceAt("2025-12-31T15:00:00Z").summarize(MEMBER_ID))
                .isEqualTo(new TrustSummary(true, TrustLevel.IDENTITY_VERIFIED));
    }

    @Test
    @DisplayName("[TR-01] 상세는 성인이면 본인확인 연령대·성별을, 미성년이면 성별만 내고 다시 동행 비율은 null이다")
    void detailExposesVerifiedValues() {
        stubRecord(NO_RECORD);
        when(repository.findByMemberId(MEMBER_ID)).thenReturn(Optional.of(recordBornIn(2007)));
        TrustSummaryService service = serviceAt("2026-10-05T03:00:00Z");
        TrustDetail adult = service.detail(MEMBER_ID);
        assertThat(adult)
                .isEqualTo(new TrustDetail(
                        true,
                        true,
                        TrustLevel.IDENTITY_VERIFIED,
                        0,
                        null,
                        0,
                        true,
                        List.of(),
                        AgeGroup.TWENTIES,
                        Gender.MALE));

        when(repository.findByMemberId(MEMBER_ID)).thenReturn(Optional.of(recordBornIn(2008)));
        TrustDetail minor = service.detail(MEMBER_ID);
        assertThat(minor)
                .isEqualTo(new TrustDetail(
                        true, false, TrustLevel.EMAIL_VERIFIED, 0, null, 0, true, List.of(), null, Gender.MALE));
    }

    @Test
    @DisplayName("[TR-01] 본인확인 기록이 없으면 상세는 단계 0이고 본인확인 값이 없다")
    void detailWithoutRecord() {
        stubRecord(NO_RECORD);
        when(repository.findByMemberId(MEMBER_ID)).thenReturn(Optional.empty());

        TrustDetail detail = serviceAt("2026-10-05T03:00:00Z").detail(MEMBER_ID);

        assertThat(detail)
                .isEqualTo(new TrustDetail(
                        false, false, TrustLevel.EMAIL_VERIFIED, 0, null, 0, true, List.of(), null, null));
    }

    @Test
    @DisplayName("[PV-01][TR-01] 탈퇴해서 출생연도·성별을 지운 본인확인 기록이면 상세는 오류 없이 단계 0이고 연령대·성별이 없다")
    void detailOfWithdrawnRecordHasNoVerifiedValues() {
        // given
        stubRecord(NO_RECORD);
        IdentityVerification withdrawn = recordBornIn(2000);
        withdrawn.withdraw(MutableClock.DEFAULT_INSTANT.plus(Duration.ofDays(30)), MutableClock.DEFAULT_INSTANT);
        when(repository.findByMemberId(MEMBER_ID)).thenReturn(Optional.of(withdrawn));

        // when
        TrustDetail detail = serviceAt("2026-10-05T03:00:00Z").detail(MEMBER_ID);

        // then
        assertThat(detail.trustLevel()).isEqualTo(TrustLevel.EMAIL_VERIFIED);
        assertThat(detail.verifiedAgeGroup()).isNull();
        assertThat(detail.verifiedGender()).isNull();
    }

    @Test
    @DisplayName("[TR-01][F-15] 상세는 동행 기록으로 단계 2를 판정하고 완료 동행·비율·임박 탈퇴·대표 태그를 채운다")
    void detailFillsCompanionRecord() {
        when(repository.findByMemberId(MEMBER_ID)).thenReturn(Optional.of(recordBornIn(2007)));
        stubRecord(new TrustRecordRow(4, 5, 4, 1, false));
        when(recordMapper.selectRevealedTagCounts(eq(MEMBER_ID), any()))
                .thenReturn(List.of(
                        new TagCountRow(CompanionReviewTag.LATE, 2),
                        new TagCountRow(CompanionReviewTag.ON_TIME, 2),
                        new TagCountRow(CompanionReviewTag.NO_SHOW, 1)));

        TrustDetail detail = serviceAt("2026-10-05T03:00:00Z").detail(MEMBER_ID);

        assertThat(detail)
                .isEqualTo(new TrustDetail(
                        true,
                        true,
                        TrustLevel.TRUSTED,
                        4,
                        80,
                        1,
                        true,
                        List.of("ON_TIME", "LATE", "NO_SHOW"),
                        AgeGroup.TWENTIES,
                        Gender.MALE));
    }

    @Test
    @DisplayName("[TR-01] 요구 단계 바로 아래인 회원은 TRUST_LEVEL_INSUFFICIENT이고, 요구 단계인 회원은 통과한다")
    void requireLevelRejectsBelowMinimumOnly() {
        TrustSummaryService service = serviceAt("2026-10-05T03:00:00Z");

        when(repository.findByMemberId(MEMBER_ID)).thenReturn(Optional.empty());
        assertInsufficient(() -> service.requireLevel(MEMBER_ID, TrustLevel.IDENTITY_VERIFIED));

        when(repository.findByMemberId(MEMBER_ID)).thenReturn(Optional.of(recordBornIn(2008)));
        assertInsufficient(() -> service.requireLevel(MEMBER_ID, TrustLevel.IDENTITY_VERIFIED));

        stubRecord(NO_RECORD);
        when(repository.findByMemberId(MEMBER_ID)).thenReturn(Optional.of(recordBornIn(2007)));
        assertThatCode(() -> service.requireLevel(MEMBER_ID, TrustLevel.IDENTITY_VERIFIED))
                .doesNotThrowAnyException();
        assertInsufficient(() -> service.requireLevel(MEMBER_ID, TrustLevel.TRUSTED));

        stubRecord(new TrustRecordRow(3, 5, 4, 2, false));
        assertThatCode(() -> service.requireLevel(MEMBER_ID, TrustLevel.TRUSTED))
                .doesNotThrowAnyException();
    }

    private static void assertInsufficient(ThrowingCallable call) {
        assertThatThrownBy(call)
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(TrustErrorCode.TRUST_LEVEL_INSUFFICIENT));
    }

    private void stubRecord(TrustRecordRow row) {
        when(recordMapper.selectCompanionRecord(eq(MEMBER_ID), any(), any())).thenReturn(row);
    }

    private TrustSummaryService serviceAt(String instant) {
        return new TrustSummaryService(repository, recordMapper, MutableClock.at(Instant.parse(instant)));
    }

    private static IdentityVerification recordBornIn(int birthYear) {
        return IdentityRecordFixture.verified(MEMBER_ID, birthYear, Gender.MALE, MutableClock.DEFAULT_INSTANT);
    }
}
