package com.moewadeul.common.error;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.moewadeul.common.patch.PatchField;
import com.moewadeul.common.profile.AgeGroup;
import com.moewadeul.common.profile.Gender;
import com.moewadeul.member.application.profile.MyInfoService;
import com.moewadeul.member.application.profile.MyInfoUpdateCommand;
import com.moewadeul.member.domain.Member;
import com.moewadeul.member.domain.MemberRepository;
import com.moewadeul.member.domain.MemberRole;
import com.moewadeul.member.domain.MemberStatus;
import com.moewadeul.trust.application.report.AdminMemberReportQueryService;
import com.moewadeul.trust.infra.report.AdminMemberReportMapper;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class EnumInputServicesTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-10-01T00:00:00Z"), ZoneOffset.UTC);

    @ParameterizedTest
    @ValueSource(strings = {"PENDING", "received", ""})
    @DisplayName("관리자 회원 신고 목록은 알 수 없는 status를 INVALID_INPUT으로 거절한다")
    void adminMemberReportListRejectsUnknownStatus(String status) {
        AdminMemberReportQueryService service = new AdminMemberReportQueryService(mock(AdminMemberReportMapper.class));

        assertThatThrownBy(() -> service.list(status, null, 0, 20))
                .satisfies(e -> assertInvalidInput(e, "알 수 없는 신고 상태예요."));
    }

    @Test
    @DisplayName("관리자 회원 신고 목록은 status를 생략하면 상태 조건 없이 조회한다")
    void adminMemberReportListWithoutStatusHasNoFilter() {
        AdminMemberReportMapper mapper = mock(AdminMemberReportMapper.class);

        new AdminMemberReportQueryService(mapper).list(null, null, 0, 20);

        verify(mapper).selectList(null, null, 0L, 21);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "twenties", "TEENS"})
    @DisplayName("내 정보 수정은 허용하지 않는 연령대를 INVALID_INPUT으로 거절한다")
    void myInfoRejectsUnknownAgeGroup(String value) {
        MyInfoService service = myInfoService(mock(Member.class));
        MyInfoUpdateCommand command =
                new MyInfoUpdateCommand(PatchField.absent(), PatchField.of(value), PatchField.absent());

        assertThatThrownBy(() -> service.update(1L, command))
                .satisfies(e ->
                        assertInvalidInput(e, "연령대는 TWENTIES, THIRTIES, FORTIES, FIFTIES, SIXTIES_PLUS 중 하나여야 해요."));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "female", "OTHER"})
    @DisplayName("내 정보 수정은 허용하지 않는 성별을 INVALID_INPUT으로 거절한다")
    void myInfoRejectsUnknownGender(String value) {
        MyInfoService service = myInfoService(mock(Member.class));
        MyInfoUpdateCommand command =
                new MyInfoUpdateCommand(PatchField.absent(), PatchField.absent(), PatchField.of(value));

        assertThatThrownBy(() -> service.update(1L, command))
                .satisfies(e -> assertInvalidInput(e, "성별은 FEMALE, MALE 중 하나여야 해요."));
    }

    @Test
    @DisplayName("내 정보 수정은 허용 목록의 연령대와 성별 이름을 그대로 반영한다")
    void myInfoAppliesAllowedNames() {
        Member member = mock(Member.class);
        when(member.getStatus()).thenReturn(MemberStatus.ACTIVE);
        when(member.getRole()).thenReturn(MemberRole.USER);
        MyInfoUpdateCommand command =
                new MyInfoUpdateCommand(PatchField.absent(), PatchField.of("SIXTIES_PLUS"), PatchField.of("FEMALE"));

        myInfoService(member).update(1L, command);

        verify(member).changeSelfAgeGroup(AgeGroup.SIXTIES_PLUS, CLOCK.instant());
        verify(member).changeSelfGender(Gender.FEMALE, CLOCK.instant());
    }

    @Test
    @DisplayName("내 정보 수정은 연령대와 성별에 null을 주면 값을 지운다")
    void myInfoClearsOnNull() {
        Member member = mock(Member.class);
        when(member.getStatus()).thenReturn(MemberStatus.ACTIVE);
        when(member.getRole()).thenReturn(MemberRole.USER);
        MyInfoService service = myInfoService(member);
        MyInfoUpdateCommand command =
                new MyInfoUpdateCommand(PatchField.absent(), PatchField.of(null), PatchField.of(null));

        assertThatCode(() -> service.update(1L, command)).doesNotThrowAnyException();

        verify(member).changeSelfAgeGroup(null, CLOCK.instant());
        verify(member).changeSelfGender(null, CLOCK.instant());
    }

    private static MyInfoService myInfoService(Member member) {
        MemberRepository memberRepository = mock(MemberRepository.class);
        when(memberRepository.findByIdForUpdate(anyLong())).thenReturn(Optional.of(member));
        return new MyInfoService(memberRepository, CLOCK);
    }

    private static void assertInvalidInput(Throwable thrown, String message) {
        assertThat(thrown).isInstanceOfSatisfying(BusinessException.class, e -> {
            assertThat(e.getErrorCode()).isEqualTo(CommonErrorCode.INVALID_INPUT);
            assertThat(e.getMessage()).isEqualTo(message);
        });
    }
}
