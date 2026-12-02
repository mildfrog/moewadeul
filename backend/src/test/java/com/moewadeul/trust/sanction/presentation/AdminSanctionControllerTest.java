package com.moewadeul.trust.sanction.presentation;

import static com.moewadeul.common.testsupport.TestCsrf.csrf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;

import com.moewadeul.common.error.BusinessException;
import com.moewadeul.common.error.GlobalExceptionHandler;
import com.moewadeul.common.security.LoginMember;
import com.moewadeul.common.security.SecurityConfig;
import com.moewadeul.common.trace.TraceIdFilter;
import com.moewadeul.trust.sanction.application.SanctionLiftResult;
import com.moewadeul.trust.sanction.application.SanctionLiftService;
import com.moewadeul.trust.sanction.domain.SanctionErrorCode;
import com.moewadeul.trust.sanction.domain.SanctionLiftReason;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@WebMvcTest(AdminSanctionController.class)
@Import({GlobalExceptionHandler.class, TraceIdFilter.class, SecurityConfig.class})
class AdminSanctionControllerTest {

    private static final String SANCTIONS = "/api/admin/sanctions";
    private static final long ADMIN_ID = 1L;

    @Autowired
    private MockMvcTester mvc;

    @MockitoBean
    private SanctionLiftService sanctionLiftService;

    @Test
    @DisplayName("[F-21] 로그인하지 않고 관리자 API를 부르면 401 AUTHENTICATION_REQUIRED이다")
    void anonymousIsUnauthorized() {
        MvcTestResult lift = mvc.post().uri(SANCTIONS + "/3/lift").with(csrf()).exchange();

        assertThat(lift).hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(lift).bodyJson().extractingPath("$.code").isEqualTo("AUTHENTICATION_REQUIRED");
        verifyNoInteractions(sanctionLiftService);
    }

    @Test
    @DisplayName("[F-21] 관리자가 아닌 회원이 관리자 API를 부르면 403 ACCESS_DENIED이다")
    void userIsForbidden() {
        MvcTestResult lift = post(member("USER"), SANCTIONS + "/3/lift", null);

        assertThat(lift).hasStatus(HttpStatus.FORBIDDEN);
        assertThat(lift).bodyJson().extractingPath("$.code").isEqualTo("ACCESS_DENIED");
        verifyNoInteractions(sanctionLiftService);
    }

    @Test
    @DisplayName("[SN-15] 제재 해제는 사유를 서비스에 넘기고 제재 ID와 상태를 응답하며, 적용 중이 아니면 409 SANCTION_INVALID_STATE이다")
    void liftReturnsStatusOrConflict() {
        when(sanctionLiftService.lift(3L, SanctionLiftReason.END_EARLY, ADMIN_ID))
                .thenReturn(new SanctionLiftResult(3L, "ENDED_EARLY"));
        when(sanctionLiftService.lift(5L, SanctionLiftReason.REVOKE, ADMIN_ID))
                .thenReturn(new SanctionLiftResult(5L, "REVOKED"));
        when(sanctionLiftService.lift(4L, SanctionLiftReason.END_EARLY, ADMIN_ID))
                .thenThrow(new BusinessException(SanctionErrorCode.SANCTION_INVALID_STATE));

        MvcTestResult endedEarly = post(admin(), SANCTIONS + "/3/lift", "{\"reason\":\"END_EARLY\"}");
        MvcTestResult revoked = post(admin(), SANCTIONS + "/5/lift", "{\"reason\":\"REVOKE\"}");
        MvcTestResult conflict = post(admin(), SANCTIONS + "/4/lift", "{\"reason\":\"END_EARLY\"}");

        assertThat(endedEarly).hasStatus(HttpStatus.OK);
        assertThat(endedEarly).bodyJson().extractingPath("$.status").isEqualTo("ENDED_EARLY");
        assertThat(revoked).hasStatus(HttpStatus.OK);
        assertThat(revoked).bodyJson().extractingPath("$.status").isEqualTo("REVOKED");
        assertThat(conflict).hasStatus(HttpStatus.CONFLICT);
        assertThat(conflict).bodyJson().extractingPath("$.code").isEqualTo("SANCTION_INVALID_STATE");
    }

    @Test
    @DisplayName("[SN-15] 제재 해제 사유가 없거나 비어 있으면 400 INVALID_INPUT이다")
    void liftRejectsMissingReason() {
        MvcTestResult noBody = post(admin(), SANCTIONS + "/3/lift", null);
        MvcTestResult emptyBody = post(admin(), SANCTIONS + "/3/lift", "{}");
        MvcTestResult nullReason = post(admin(), SANCTIONS + "/3/lift", "{\"reason\":null}");
        MvcTestResult blankReason = post(admin(), SANCTIONS + "/3/lift", "{\"reason\":\" \"}");

        for (MvcTestResult result : List.of(noBody, emptyBody, nullReason, blankReason)) {
            assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
            assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("INVALID_INPUT");
        }
        verifyNoInteractions(sanctionLiftService);
    }

    private MvcTestResult post(RequestPostProcessor login, String path, String body) {
        var request = mvc.post().uri(path).with(login).with(csrf());
        if (body == null) {
            return request.exchange();
        }
        return request.contentType(MediaType.APPLICATION_JSON).content(body).exchange();
    }

    private static RequestPostProcessor admin() {
        return member("ADMIN");
    }

    private static RequestPostProcessor member(String role) {
        LoginMember loginMember = new LoginMember(ADMIN_ID, role, true);
        return authentication(UsernamePasswordAuthenticationToken.authenticated(
                loginMember,
                null,
                List.of(
                        new SimpleGrantedAuthority("ROLE_" + role),
                        new SimpleGrantedAuthority(LoginMember.AUTHORITY_EMAIL_VERIFIED))));
    }
}
