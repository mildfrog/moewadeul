package com.moewadeul.basecamp.membership.application;

import static com.moewadeul.common.testsupport.TestCsrf.csrf;
import static org.assertj.core.api.Assertions.assertThat;

import com.moewadeul.basecamp.lifecycle.application.BasecampApiFixture;
import com.moewadeul.common.testsupport.IntegrationTest;
import com.moewadeul.common.testsupport.MemberRepositoryFixture;
import com.moewadeul.member.account.domain.Member;
import com.moewadeul.member.verification.application.EmailVerificationFixture;
import com.moewadeul.outbox.event.domain.OutboxLane;
import com.moewadeul.outbox.relay.application.OutboxFixture;
import jakarta.servlet.http.Cookie;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@IntegrationTest
@AutoConfigureMockMvc
class BasecampApprovalNotificationIntegrationTest {

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private MemberRepositoryFixture memberRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private EmailVerificationFixture emailVerificationIssuer;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private OutboxFixture outbox;

    private BasecampApiFixture fixture;
    private Member leader;
    private Cookie leaderSession;
    private Member applicant;
    private Cookie applicantSession;
    private long basecampId;

    @BeforeEach
    void setUp() {
        fixture = new BasecampApiFixture(mvc, memberRepository, passwordEncoder, emailVerificationIssuer, jdbc);
        leader = fixture.saveMember();
        leaderSession = fixture.identityVerifiedSession(leader, "FEMALE");
        applicant = fixture.saveMember();
        applicantSession = fixture.identityVerifiedSession(applicant, "MALE");
        long spotId = fixture.insertSpot("개머리언덕", 37.25, 127.25);
        basecampId = fixture.insertBasecamp(leader, spotId, "RECRUITING", BasecampApiFixture.DEFAULT_START_DATE);
    }

    @Test
    @DisplayName("[F-20][F-13] 캠프 리더가 승인하고 이벤트를 발행하면 신청자의 알림함에 합류 승인 알림이 생기고 캠프 리더에게는 생기지 않는다")
    void approvalNotifiesApplicantAfterPublish() {
        // given
        fixture.insertApplicationRow(basecampId, applicant, "PENDING");
        long applicationId = jdbc.queryForObject("SELECT MAX(id) FROM basecamp_application", Long.class);

        // when
        MvcTestResult approved = mvc.post()
                .uri("/api/basecamps/" + basecampId + "/applications/" + applicationId + "/approve")
                .with(csrf())
                .cookie(leaderSession)
                .exchange();
        outbox.publishPending(OutboxLane.DEFAULT);

        // then
        assertThat(approved).hasStatus(HttpStatus.OK);
        List<Map<String, Object>> notifications =
                jdbc.queryForList("SELECT member_id, type, title, link, read_at FROM notification");
        assertThat(notifications).hasSize(1);
        assertThat(notifications.get(0))
                .containsEntry("member_id", applicant.getId())
                .containsEntry("type", "BASECAMP_APPROVED")
                .containsEntry("title", "합류 승인")
                .containsEntry("link", "/basecamps/" + basecampId)
                .containsEntry("read_at", null);
        MvcTestResult inbox =
                mvc.get().uri("/api/me/notifications").cookie(applicantSession).exchange();
        assertThat(inbox).hasStatus(HttpStatus.OK);
        assertThat(inbox).bodyJson().extractingPath("$.content[0].type").isEqualTo("BASECAMP_APPROVED");
        MvcTestResult leaderInbox =
                mvc.get().uri("/api/me/notifications").cookie(leaderSession).exchange();
        assertThat(leaderInbox).bodyJson().extractingPath("$.content").asArray().isEmpty();
    }
}
