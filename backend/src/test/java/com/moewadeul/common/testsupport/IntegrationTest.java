package com.moewadeul.common.testsupport;

import com.moewadeul.basecamp.lifecycle.BasecampLifecycleFixture;
import com.moewadeul.basecamp.membership.BasecampMembershipFixture;
import com.moewadeul.common.mail.TestMailSenderConfig;
import com.moewadeul.content.comment.CommunityCommentFixture;
import com.moewadeul.content.memory.MemoryFixture;
import com.moewadeul.content.moderation.ContentModerationFixture;
import com.moewadeul.content.post.CommunityPostFixture;
import com.moewadeul.content.report.ContentReportFixture;
import com.moewadeul.idempotency.execution.IdempotencyFixture;
import com.moewadeul.member.application.login.LoginIpFailureLimiterResetExtension;
import com.moewadeul.outbox.relay.OutboxFixture;
import com.moewadeul.outbox.relay.RecordingOutboxEventHandler;
import com.moewadeul.program.catalog.ProgramCatalogFixture;
import com.moewadeul.program.enrollment.ProgramEnrollmentFixture;
import com.moewadeul.program.enrollment.SoldOutProgramsResetExtension;
import com.moewadeul.publicdata.park.ParkBoundaryFixture;
import com.moewadeul.spot.bakji.BakjiFeedbackFixture;
import com.moewadeul.spot.detail.SpotDetailQueryFixture;
import com.moewadeul.spot.moderation.SpotModerationFixture;
import com.moewadeul.spot.park.ParkAreaJudgeFixture;
import com.moewadeul.weather.forecast.WeatherCacheResetExtension;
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
