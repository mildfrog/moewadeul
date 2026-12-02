package com.moewadeul.common.testsupport;

import com.moewadeul.basecamp.lifecycle.application.BasecampLifecycleFixture;
import com.moewadeul.basecamp.membership.application.BasecampMembershipFixture;
import com.moewadeul.common.mail.TestMailSenderConfig;
import com.moewadeul.content.comment.application.CommunityCommentFixture;
import com.moewadeul.content.memory.application.MemoryFixture;
import com.moewadeul.content.moderation.application.ContentModerationFixture;
import com.moewadeul.content.post.application.CommunityPostFixture;
import com.moewadeul.content.report.application.ContentReportFixture;
import com.moewadeul.idempotency.execution.domain.IdempotencyFixture;
import com.moewadeul.member.login.application.LoginFixture;
import com.moewadeul.member.login.application.LoginIpFailureLimiterResetExtension;
import com.moewadeul.member.password.domain.PasswordFixture;
import com.moewadeul.member.signup.application.SignupFixture;
import com.moewadeul.member.verification.application.EmailVerificationFixture;
import com.moewadeul.outbox.relay.application.OutboxFixture;
import com.moewadeul.outbox.relay.application.RecordingOutboxEventHandler;
import com.moewadeul.program.enrollment.application.ProgramEnrollmentFixture;
import com.moewadeul.program.enrollment.application.SoldOutProgramsResetExtension;
import com.moewadeul.program.management.application.ProgramCatalogFixture;
import com.moewadeul.publicdata.park.application.ParkBoundaryFixture;
import com.moewadeul.spot.bakji.application.BakjiFeedbackFixture;
import com.moewadeul.spot.moderation.application.SpotModerationFixture;
import com.moewadeul.spot.park.application.ParkAreaJudgeFixture;
import com.moewadeul.spotdetail.page.application.SpotDetailQueryFixture;
import com.moewadeul.trust.companion.application.ReceivedReviewFixture;
import com.moewadeul.trust.identity.application.CiRetentionFixture;
import com.moewadeul.trust.identity.application.IdentityVerifyFixture;
import com.moewadeul.trust.profile.infrastructure.TrustRecordFixture;
import com.moewadeul.trust.report.application.MemberReportServiceFixture;
import com.moewadeul.trust.sanction.application.SanctionExpiryFixture;
import com.moewadeul.trust.sanction.domain.SanctionLiftFixture;
import com.moewadeul.weather.forecast.application.WeatherCacheResetExtension;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.context.annotation.Import;
import org.springframework.core.annotation.AliasFor;
import org.springframework.test.context.ActiveProfiles;

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Tag("integration")
@SpringBootTest
@ActiveProfiles("test")
@Import({
    MySqlTestContainerConfig.class,
    TestClockConfig.class,
    MemberFixture.class,
    MemberRepositoryFixture.class,
    SignupFixture.class,
    EmailVerificationFixture.class,
    MemberReportServiceFixture.class,
    PasswordFixture.class,
    TrustRecordFixture.class,
    CiRetentionFixture.class,
    ReceivedReviewFixture.class,
    SanctionExpiryFixture.class,
    SanctionLiftFixture.class,
    LoginFixture.class,
    IdentityVerifyFixture.class,
    SpotFixture.class,
    BasecampFixture.class,
    IdentityVerificationFixture.class,
    ProtectedAreaFixture.class,
    BakjiDetailFixture.class,
    PublicSpotDetailFixture.class,
    BakjiReportFixture.class,
    BakjiConfirmationFixture.class,
    SpotReviewFixture.class,
    CommunityPostFixture.class,
    CommunityCommentFixture.class,
    MemoryFixture.class,
    ContentModerationFixture.class,
    ContentReportFixture.class,
    ProgramFixture.class,
    ProgramApplicationFixture.class,
    PaymentFixture.class,
    ProgramVacancyAlertFixture.class,
    SyncJobRunFixture.class,
    SanctionRowFixture.class,
    MemberReportRowFixture.class,
    CompanionReviewRowFixture.class,
    CommunityReportRowFixture.class,
    MemoryReportRowFixture.class,
    CommunityPostRowFixture.class,
    CommunityCommentRowFixture.class,
    CommunityImageRowFixture.class,
    MemoryRowFixture.class,
    MemoryLikeRowFixture.class,
    NotificationRowFixture.class,
    NotificationSettingRowFixture.class,
    MemberRowFixture.class,
    EmailVerificationRowFixture.class,
    PasswordResetTokenRowFixture.class,
    LoginHistoryRowFixture.class,
    OutboxEventRowFixture.class,
    IdempotencyRecordRowFixture.class,
    IdempotencyFixture.class,
    OutboxFixture.class,
    BasecampLifecycleFixture.class,
    BasecampMembershipFixture.class,
    ProgramCatalogFixture.class,
    ProgramEnrollmentFixture.class,
    BakjiFeedbackFixture.class,
    SpotDetailQueryFixture.class,
    SpotModerationFixture.class,
    ParkAreaJudgeFixture.class,
    ParkBoundaryFixture.class,
    TestMailSenderConfig.class,
    TestImageStorageConfig.class,
    RecordingOutboxEventHandler.Config.class,
    WireMockTestConfig.class
})
@ExtendWith({
    DatabaseCleanupExtension.class,
    ClockResetExtension.class,
    WireMockResetExtension.class,
    ImageStorageResetExtension.class,
    WeatherCacheResetExtension.class,
    LoginIpFailureLimiterResetExtension.class,
    SoldOutProgramsResetExtension.class
})
public @interface IntegrationTest {

    @AliasFor(annotation = SpringBootTest.class, attribute = "webEnvironment")
    WebEnvironment webEnvironment() default WebEnvironment.MOCK;
}
