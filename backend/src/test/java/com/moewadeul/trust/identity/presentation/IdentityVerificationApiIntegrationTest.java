package com.moewadeul.trust.identity.presentation;

import static com.moewadeul.common.testsupport.TestCsrf.csrf;
import static org.assertj.core.api.Assertions.assertThat;

import com.moewadeul.common.profile.Gender;
import com.moewadeul.common.testsupport.IntegrationTest;
import com.moewadeul.common.testsupport.MemberFixture;
import com.moewadeul.common.testsupport.MutableClock;
import com.moewadeul.common.testsupport.TestSequence;
import com.moewadeul.member.account.domain.Member;
import com.moewadeul.member.verification.application.EmailVerificationFixture;
import com.moewadeul.trust.identity.domain.CiHash;
import com.moewadeul.trust.identity.domain.CiHasher;
import com.moewadeul.trust.identity.domain.IdentityClaim;
import com.moewadeul.trust.identity.domain.IdentityProvider;
import jakarta.servlet.http.Cookie;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Map;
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
class IdentityVerificationApiIntegrationTest {

    private static final String PATH = "/api/me/identity-verification";
    private static final String VALID_PASSWORD = "Valid-pass1";
    private static final String SESSION_COOKIE = "SESSION";
    private static final String LOCAL_IP = "127.0.0.1";

    private static final int ADULT_BIRTH_YEAR = 2007;
    private static final int MINOR_BIRTH_YEAR = 2008;

    @Autowired
    private MutableClock clock;

    @Autowired
    private MemberFixture memberFixture;

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private EmailVerificationFixture emailVerificationIssuer;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private CiHasher ciHasher;

    @Autowired
    private IdentityProvider identityProvider;

    @Test
    @DisplayName("[F-11][ID-01][ID-02] 본인확인하면 200 {true, true, 1}이고, DB에는 출생연도·성별·CI 해시만 저장되고 CI 원값과 식별 문자열은 없다")
    void storesOnlyMinimalData() {
        // given
        Member member = memberFixture.saveWithPassword(VALID_PASSWORD);
        Cookie session = verifiedSession(member);

        // when
        MvcTestResult result = verify(session, ADULT_BIRTH_YEAR, "FEMALE", "demo-person-1");

        // then
        assertThat(result).hasStatus(HttpStatus.OK);
        assertThat(result).bodyJson().isStrictlyEqualTo("""
                { "identityVerified": true, "adult": true, "trustLevel": 1 }
                """);
        Map<String, Object> row =
                jdbc.queryForMap("SELECT * FROM identity_verification WHERE member_id = ?", member.getId());
        assertThat(row.get("birth_year")).isEqualTo(ADULT_BIRTH_YEAR);
        assertThat(row.get("gender")).isEqualTo("FEMALE");
        assertThat(row.get("provider")).isEqualTo("FAKE");
        assertThat(row.get("verified_at")).isEqualTo(LocalDateTime.ofInstant(clock.instant(), ZoneOffset.UTC));
        assertThat(row.get("ci_retained_until")).isNull();
        String ciHash = (String) row.get("ci_hash");
        assertThat(ciHash).matches("[0-9a-f]{64}").doesNotContain("demo-person-1");
        CiHash expected = ciHasher.hash(identityProvider
                .verify(new IdentityClaim(ADULT_BIRTH_YEAR, Gender.FEMALE, "demo-person-1"))
                .ci());
        assertThat(ciHash).isEqualTo(expected.value());
        assertThat(row.values())
                .noneMatch(value -> value != null && value.toString().contains("demo-person-1"));
    }

    @Test
    @DisplayName("[ID-01] 이미 본인확인한 회원이 다시 요청하면 409 IDENTITY_ALREADY_VERIFIED이고 기록은 하나다")
    void secondRequestIsConflict() {
        Member member = memberFixture.saveWithPassword(VALID_PASSWORD);
        Cookie session = verifiedSession(member);
        verify(session, ADULT_BIRTH_YEAR, "FEMALE", "demo-person-1");

        MvcTestResult result = verify(session, ADULT_BIRTH_YEAR, "FEMALE", "demo-person-2");

        assertThat(result).hasStatus(HttpStatus.CONFLICT);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("IDENTITY_ALREADY_VERIFIED");
        assertThat(rowCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("[ID-04] 다른 회원이 같은 시연용 식별 문자열로 본인확인하면 409 IDENTITY_CI_DUPLICATED이고, 다른 문자열이면 성공한다")
    void sameKeyFromAnotherMemberIsConflict() {
        Cookie first = verifiedSession(memberFixture.saveWithPassword(VALID_PASSWORD));
        Cookie second = verifiedSession(memberFixture.saveWithPassword(VALID_PASSWORD));
        Cookie third = verifiedSession(memberFixture.saveWithPassword(VALID_PASSWORD));
        verify(first, ADULT_BIRTH_YEAR, "FEMALE", "demo-person-1");

        MvcTestResult duplicated = verify(second, ADULT_BIRTH_YEAR, "FEMALE", "demo-person-1");
        MvcTestResult other = verify(third, ADULT_BIRTH_YEAR, "MALE", "demo-person-3");

        assertThat(duplicated).hasStatus(HttpStatus.CONFLICT);
        assertThat(duplicated).bodyJson().extractingPath("$.code").isEqualTo("IDENTITY_CI_DUPLICATED");
        assertThat(other).hasStatus(HttpStatus.OK);
        assertThat(rowCount()).isEqualTo(2);
    }

    @Test
    @DisplayName("[ID-03] 올해에서 18을 뺀 해에 태어난 회원은 200 {true, false, 0}이고 기록은 저장된다")
    void minorIsVerifiedButNotAdult() {
        Member member = memberFixture.saveWithPassword(VALID_PASSWORD);
        Cookie session = verifiedSession(member);

        MvcTestResult result = verify(session, MINOR_BIRTH_YEAR, "MALE", "demo-minor");

        assertThat(result).hasStatus(HttpStatus.OK);
        assertThat(result).bodyJson().isStrictlyEqualTo("""
                { "identityVerified": true, "adult": false, "trustLevel": 0 }
                """);
        assertThat(rowCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("[F-11] 출생연도가 범위를 벗어나거나 필드가 빠지면 400 INVALID_INPUT이고 저장하지 않는다")
    void invalidInputIsRejected() {
        Cookie session = verifiedSession(memberFixture.saveWithPassword(VALID_PASSWORD));

        MvcTestResult tooOld = verify(session, 1899, "FEMALE", "demo-1");
        MvcTestResult future = verify(session, 2027, "FEMALE", "demo-1");
        MvcTestResult badGender =
                send(session, "{\"birthYear\":1995,\"gender\":\"OTHER\",\"demoIdentityKey\":\"demo-1\"}");

        assertThat(tooOld).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(tooOld).bodyJson().extractingPath("$.code").isEqualTo("INVALID_INPUT");
        assertThat(future).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(badGender).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(rowCount()).isZero();
    }

    @Test
    @DisplayName("[TR-03] 이메일 인증 전인 회원은 403 MEMBER_NOT_VERIFIED이고 저장하지 않는다")
    void emailUnverifiedMemberIsForbidden() {
        Cookie session = login(memberFixture.saveWithPassword(VALID_PASSWORD));

        MvcTestResult result = verify(session, ADULT_BIRTH_YEAR, "FEMALE", "demo-1");

        assertThat(result).hasStatus(HttpStatus.FORBIDDEN);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("MEMBER_NOT_VERIFIED");
        assertThat(rowCount()).isZero();
    }

    @Test
    @DisplayName("[F-11] 본인확인한 뒤 GET /api/me가 identityVerified와 trustLevel을 반영한다")
    void meReflectsVerification() throws Exception {
        Cookie session = verifiedSession(memberFixture.saveWithPassword(VALID_PASSWORD));
        verify(session, ADULT_BIRTH_YEAR, "FEMALE", "demo-1");

        MvcTestResult me = mvc.get().uri("/api/me").cookie(session).exchange();

        assertThat(me).hasStatus(HttpStatus.OK);
        assertThat(me).bodyJson().extractingPath("$.identityVerified").isEqualTo(true);
        assertThat(me).bodyJson().extractingPath("$.trustLevel").isEqualTo(1);
        assertThat(me.getResponse().getContentAsString())
                .doesNotContain("birthYear")
                .doesNotContain("ciHash");
    }

    private int rowCount() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM identity_verification", Integer.class);
    }

    private MvcTestResult verify(Cookie session, int birthYear, String gender, String demoIdentityKey) {
        return send(
                session,
                "{\"birthYear\":%d,\"gender\":\"%s\",\"demoIdentityKey\":\"%s\"}"
                        .formatted(birthYear, gender, demoIdentityKey));
    }

    private MvcTestResult send(Cookie session, String body) {
        return mvc.post()
                .uri(PATH)
                .with(csrf())
                .cookie(session)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)
                .exchange();
    }

    private Cookie login(Member member) {
        MvcTestResult result = mvc.post()
                .uri("/api/auth/login")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(member.getEmail(), VALID_PASSWORD))
                .exchange();
        assertThat(result).hasStatus(HttpStatus.OK);
        Cookie session = result.getResponse().getCookie(SESSION_COOKIE);
        assertThat(session).isNotNull();
        return session;
    }

    private Cookie verifiedSession(Member member) {
        Cookie session = login(member);
        String code = emailVerificationIssuer.issueCode(member.getId(), LOCAL_IP, TestSequence.next());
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
