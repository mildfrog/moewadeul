package com.moewadeul.program.enrollment.presentation;

import static com.moewadeul.common.testsupport.TestCsrf.csrf;
import static org.assertj.core.api.Assertions.assertThat;

import com.moewadeul.common.testsupport.IntegrationTest;
import com.moewadeul.common.testsupport.MemberFixture;
import com.moewadeul.common.testsupport.MemberRepositoryFixture;
import com.moewadeul.common.testsupport.TestSequence;
import com.moewadeul.member.account.domain.Member;
import com.moewadeul.member.verification.application.EmailVerificationFixture;
import com.moewadeul.program.enrollment.application.ProgramApplyFixture;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@IntegrationTest
@AutoConfigureMockMvc
class ProgramApplicationOwnerApiIntegrationTest {

    private static final String PASSWORD = "Valid-pass1";
    private static final String SESSION_COOKIE = "SESSION";

    @Autowired
    private MemberFixture memberFixture;

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private MemberRepositoryFixture memberRepository;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private EmailVerificationFixture emailVerificationIssuer;

    private ProgramApplyFixture fixture;
    private long applicationId;
    private Cookie otherSession;

    @BeforeEach
    void setUp() {
        fixture = new ProgramApplyFixture(jdbc, memberRepository);
        Member applicant = memberFixture.saveWithPassword(PASSWORD);
        long programId = fixture.saveProgram(3, false);
        applicationId = fixture.saveApplication(programId, applicant.getId(), "PENDING_PAYMENT");
        otherSession = login(memberFixture.saveWithPassword(PASSWORD));
    }

    @Test
    @DisplayName("[F-19][NFR-07] 신청자가 아닌 회원이 남의 신청을 결제하면 403 ACCESS_DENIED로 응답하고 신청은 결제 대기로 남는다")
    void otherMemberCannotPay() {
        // when
        MvcTestResult result = mvc.post()
                .uri("/api/program-applications/" + applicationId + "/pay")
                .header("Idempotency-Key", "other-pay-1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"method\":\"FAKE_CARD\"}")
                .with(csrf())
                .cookie(otherSession)
                .exchange();

        // then
        assertThat(result).hasStatus(HttpStatus.FORBIDDEN);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("ACCESS_DENIED");
        assertThat(fixture.applicationStatus(applicationId)).isEqualTo("PENDING_PAYMENT");
    }

    @Test
    @DisplayName("[F-19][NFR-07] 신청자가 아닌 회원이 남의 신청을 취소하면 403 ACCESS_DENIED로 응답하고 신청은 결제 대기로 남는다")
    void otherMemberCannotCancel() {
        // when
        MvcTestResult result = mvc.post()
                .uri("/api/program-applications/" + applicationId + "/cancel")
                .with(csrf())
                .cookie(otherSession)
                .exchange();

        // then
        assertThat(result).hasStatus(HttpStatus.FORBIDDEN);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("ACCESS_DENIED");
        assertThat(fixture.applicationStatus(applicationId)).isEqualTo("PENDING_PAYMENT");
    }

    private Cookie login(Member member) {
        MvcTestResult result = mvc.post()
                .uri("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + member.getEmail() + "\",\"password\":\"" + PASSWORD + "\"}")
                .with(csrf())
                .exchange();
        assertThat(result).hasStatus(HttpStatus.OK);
        Cookie session = result.getResponse().getCookie(SESSION_COOKIE);
        assertThat(session).isNotNull();
        String code = emailVerificationIssuer.issueCode(member.getId(), "127.0.0.1", TestSequence.next());
        MvcTestResult verified = mvc.post()
                .uri("/api/me/email-verification")
                .with(csrf())
                .cookie(session)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"code\":\"%s\"}".formatted(code))
                .exchange();
        assertThat(verified).hasStatus(HttpStatus.OK);
        return session;
    }
}
