package com.moewadeul.common.architecture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ArchitectureRulesTest {

    private static final String FIXTURE_PACKAGE = "com.moewadeul.common.architecture.fixture";
    private static final String COMPLIANT = "compliant";
    // 앱의 컴포넌트·엔티티·매퍼 스캔이 com.moewadeul 아래를 모두 읽으므로, @Service·@Entity·@Mapper 를 단 C 배치 픽스처는 그 밖에 둔다.
    private static final String C_FIXTURE_PACKAGE = "archfixture.c";

    private static JavaClasses fixtureClasses;

    private enum Rule {
        MODULE_DEPENDENCY(ArchitectureRules::moduleDependencyRule),
        CROSS_MODULE_ACCESS(ArchitectureRules::crossModuleAccessRule),
        DOMAIN_INDEPENDENCE(ArchitectureRules::domainIndependenceRule),
        API_PERSISTENCE(ArchitectureRules::apiPersistenceRule),
        TRANSACTIONAL_PLACEMENT(ArchitectureRules::transactionalPlacementRule),
        APPLIER_VISIBILITY(ArchitectureRules::applierVisibilityRule),
        APPLIER_CALLER(ArchitectureRules::applierCallerRule),
        SCHEDULED_JOB_RUNNER(ArchitectureRules::scheduledJobsRunThroughRunnerRule),
        APPLICATION_JPA_REPOSITORY(ArchitectureRules::applicationJpaRepositoryRule),
        DOMAIN_PORT(ArchitectureRules::domainPortRule),
        API_EXTERNAL_ADAPTER(ArchitectureRules::apiExternalAdapterRule),
        SCHEDULED_TASK_REGISTRAR(ArchitectureRules::scheduledTaskRegistrarUsesRunnerRule),
        NO_IMPLICIT_SYSTEM_CLOCK(ArchitectureRules::noImplicitSystemClockRule),
        COMMON_NO_SCHEDULER(ArchitectureRules::commonHasNoSchedulerRule),
        PROXIED_INTERFACE_SIGNATURE(ArchitectureRules::proxiedInterfaceSignatureRule),
        ADMIN_RESPONSE_PERSONAL_CONTACT(ArchitectureRules::adminResponsesHidePersonalContactRule);

        private final Function<String, ArchRule> factory;

        Rule(Function<String, ArchRule> factory) {
            this.factory = factory;
        }

        void check(String subRoot) {
            checkAt(FIXTURE_PACKAGE + "." + subRoot);
        }

        void checkAt(String root) {
            factory.apply(root).check(fixtureClasses);
        }
    }

    @BeforeAll
    static void importFixtureClasses() {
        fixtureClasses = new ClassFileImporter().importPackages(FIXTURE_PACKAGE, C_FIXTURE_PACKAGE);
    }

    @Test
    @DisplayName(
            "[ADR-005] 허용된 모듈 방향, application 경유, 계층 분리, application의 @Transactional, package-private Applier는 모든 규칙을 통과한다")
    void compliantStructurePassesAllRules() {
        for (Rule rule : Rule.values()) {
            assertThatCode(() -> rule.check(COMPLIANT)).as(rule.name()).doesNotThrowAnyException();
        }
    }

    @Test
    @DisplayName("[ADR-005] 허용 목록에 없는 모듈 방향의 의존은 R1 위반이다")
    void moduleDependencyRuleRejectsForbiddenDirection() {
        assertOnlyRuleFails(
                Rule.MODULE_DEPENDENCY,
                "violation.r1.direction",
                "member.application.MemberService",
                "basecamp.application.CampService");
    }

    @Test
    @DisplayName("[ADR-005] common이 도메인 모듈에 의존하면 R1 위반이다")
    void moduleDependencyRuleRejectsCommonDependingOnModule() {
        assertOnlyRuleFails(
                Rule.MODULE_DEPENDENCY,
                "violation.r1.common",
                "common.support.Util",
                "member.application.MemberService");
    }

    @Test
    @DisplayName("[ADR-005] 등록되지 않은 모듈의 클래스는 R1 위반이다")
    void moduleDependencyRuleRejectsUnregisteredModule() {
        assertOnlyRuleFails(Rule.MODULE_DEPENDENCY, "violation.r1.unregistered", "billing.application.InvoiceService");
    }

    @Test
    @DisplayName("[ADR-005] 다른 모듈의 domain 클래스를 쓰면 R2 위반이다")
    void crossModuleAccessRuleRejectsOtherModuleDomain() {
        assertOnlyRuleFails(
                Rule.CROSS_MODULE_ACCESS,
                "violation.r2.internal",
                "trip.application.ReviewService",
                "spot.domain.Spot");
    }

    @Test
    @DisplayName("[ADR-005] domain이 같은 모듈의 api·application·infra에 의존하면 R3 위반이다")
    void domainIndependenceRuleRejectsOutwardDependency() {
        assertOnlyRuleFails(
                Rule.DOMAIN_INDEPENDENCE,
                "violation.r3.outward",
                "member.domain.Member",
                "member.infra.MemberPersistence",
                "member.domain.Address",
                "member.api.MemberController",
                "member.domain.Profile",
                "member.application.MemberService");
    }

    @Test
    @DisplayName("[ADR-005] common.<패키지>.domain이나 모듈 domain이 common의 application·infra에 의존하면 R3 위반이다")
    void domainIndependenceRuleRejectsDependencyOnCommonOuterLayers() {
        assertOnlyRuleFails(
                Rule.DOMAIN_INDEPENDENCE,
                "violation.r3.common",
                "common.media.domain.Media",
                "common.media.infra.MediaRow",
                "member.domain.Member",
                "common.media.application.MediaUploader");
    }

    @Test
    @DisplayName("[ADR-005] api가 common.<패키지>.infra를 쓰면 R4 위반이다")
    void apiPersistenceRuleRejectsCommonInfraDependency() {
        assertOnlyRuleFails(
                Rule.API_PERSISTENCE,
                "violation.r4.common",
                "member.api.MemberController",
                "common.media.infra.MediaRow");
    }

    @Test
    @DisplayName("[ADR-005] api가 infra 패키지를 쓰면 R4 위반이다")
    void apiPersistenceRuleRejectsInfraDependency() {
        assertOnlyRuleFails(
                Rule.API_PERSISTENCE,
                "violation.r4.infra",
                "member.api.MemberController",
                "member.infra.MemberPersistence");
    }

    @Test
    @DisplayName("[ADR-005] api가 Repository 이름이나 Spring Data 리포지토리를 쓰면 R4 위반이다")
    void apiPersistenceRuleRejectsRepositoryDependency() {
        assertOnlyRuleFails(
                Rule.API_PERSISTENCE,
                "violation.r4.repository",
                "member.api.MemberController",
                "member.domain.MemberRepository",
                "member.api.ProfileController",
                "member.domain.ProfileStore");
    }

    @Test
    @DisplayName("[ADR-005] application 밖의 클래스·메서드·메타 애너테이션 @Transactional은 R5 위반이다")
    void transactionalPlacementRuleRejectsTransactionalOutsideApplication() {
        assertOnlyRuleFails(
                Rule.TRANSACTIONAL_PLACEMENT,
                "violation.r5.misplaced",
                "member.domain.Member",
                "member.infra.MemberPersistence.save",
                "member.api.MemberController");
    }

    @Test
    @DisplayName("[ADR-005] public *Applier 는 R6 위반이다")
    void applierVisibilityRuleRejectsPublicApplier() {
        assertOnlyRuleFails(Rule.APPLIER_VISIBILITY, "violation.r6.exposed", "member.application.MemberApplier");
    }

    @Test
    @DisplayName("[ADR-012] run·runCountingFailures 를 부르지 않는 @Scheduled·@Schedules 메서드는 R7 위반이다")
    void scheduledJobRuleRejectsSchedulerBypassingRunner() {
        assertOnlyRuleFails(
                Rule.SCHEDULED_JOB_RUNNER,
                "violation.r7.bypass",
                "member.application.MemberCleanupScheduler.cleanUp",
                "member.application.MemberRegisterOnlyScheduler.cleanUp",
                "member.application.MemberMultiScheduleScheduler.cleanUp");
    }

    @Test
    @DisplayName("[ADR-005] *Service 가 아닌 클래스가 *Applier 를 부르면 R8 위반이다")
    void applierCallerRuleRejectsNonServiceCaller() {
        assertOnlyRuleFails(Rule.APPLIER_CALLER, "violation.r8.caller", "member.application.MemberCleanupJob");
    }

    @Test
    @DisplayName("[ADR-005] OutsideTransaction 가드 없이 *Applier 를 부르는 *Service 는 R8 위반이다")
    void applierCallerRuleRejectsUnguardedService() {
        assertOnlyRuleFails(Rule.APPLIER_CALLER, "violation.r8.unguarded", "member.application.MemberService");
    }

    @Test
    @DisplayName("[ADR-009] application이 *JpaRepository나 Spring Data 리포지토리를 쓰면 R9 위반이고, domain 저장소 포트는 허용한다")
    void applicationJpaRepositoryRuleRejectsJpaRepositoryDependency() {
        assertOnlyRuleFails(
                Rule.APPLICATION_JPA_REPOSITORY,
                "violation.r9.jpa",
                "member.application.MemberService",
                "member.infra.MemberJpaRepository",
                "member.application.ProfileService",
                "member.infra.ProfileStore");
        assertThatThrownBy(() -> Rule.APPLICATION_JPA_REPOSITORY.check("violation.r9.jpa"))
                .hasMessageNotContaining("MemberFinder");
    }

    @Test
    @DisplayName("[ADR-009] infra가 구현하는 domain 인터페이스의 이름이 Repository로 끝나지 않으면 R10 위반이다")
    void domainPortRuleRejectsNonRepositoryPort() {
        assertOnlyRuleFails(
                Rule.DOMAIN_PORT,
                "violation.r10.port",
                "member.domain.MemberGateway",
                "member.infra.MemberGatewayAdapter");
        assertThatThrownBy(() -> Rule.DOMAIN_PORT.check("violation.r10.port")).hasMessageNotContaining("MemberPolicy");
    }

    @Test
    @DisplayName("[ADR-009] common.<패키지>.domain 인터페이스를 common의 infra나 계층 없는 어댑터가 구현하면 R10 위반이다")
    void domainPortRuleRejectsCommonAdapterImplementation() {
        assertOnlyRuleFails(
                Rule.DOMAIN_PORT,
                "violation.r10.common",
                "common.media.domain.MediaScanner",
                "common.media.infra.S3MediaScanner",
                "common.media.domain.MediaNotifier",
                "common.mail.MailMediaNotifier");
    }

    @Test
    @DisplayName("[ADR-005] api가 common.storage·common.mail 을 쓰면 R11 위반이다")
    void apiExternalAdapterRuleRejectsStorageAndMailDependency() {
        assertOnlyRuleFails(
                Rule.API_EXTERNAL_ADAPTER,
                "violation.r11.adapter",
                "member.api.MemberController",
                "common.storage.ImageStorage",
                "member.api.NoticeController",
                "common.mail.MailSender");
    }

    @Test
    @DisplayName("[ADR-012] ScheduledJobRunner 를 거치지 않거나 register 만 부르고 ScheduledTaskRegistrar 에 작업을 등록하면 R12 위반이다")
    void scheduledTaskRegistrarRuleRejectsRegistrarBypassingRunner() {
        assertOnlyRuleFails(
                Rule.SCHEDULED_TASK_REGISTRAR,
                "violation.r12.registrar",
                "member.application.MemberTaskRegistrar",
                "member.application.MemberRegisterOnlyRegistrar");
    }

    @Test
    @DisplayName("[ADR-005] ClockConfig 밖에서 now()·now(ZoneId)·Clock.system*을 부르면 R13 위반이다")
    void noImplicitSystemClockRuleRejectsDirectSystemClockRead() {
        assertOnlyRuleFails(
                Rule.NO_IMPLICIT_SYSTEM_CLOCK,
                "violation.r13.now",
                "member.application.MemberExpiryService",
                "member.application.MemberClockFactory");
    }

    @Test
    @DisplayName("[NFR-11] /api/admin 응답에서 중첩 record와 컬렉션 안까지 따라가 email·phone·contact·ci 이름 필드를 찾는다")
    void adminResponseRuleRejectsPersonalContactFields() {
        assertOnlyRuleFails(
                Rule.ADMIN_RESPONSE_PERSONAL_CONTACT,
                "violation.nfr11.leak",
                "admin.api.ContactBlock.phoneNumber",
                "admin.api.AdminSanctionController$SanctionDetail.memberCI",
                "admin.api.AdminJoinedController$LedgerRow.contact",
                "admin.api.AdminSanctionController$ArrayRow.phone");
        assertThatThrownBy(() -> Rule.ADMIN_RESPONSE_PERSONAL_CONTACT.check("violation.nfr11.leak"))
                .hasMessageNotContaining("ProfileResponse");
    }

    @Test
    @DisplayName("[NFR-11] /api/admin 응답이 sealed 인터페이스면 허용된 하위 타입의 필드까지, 열린 인터페이스면 구현 타입의 필드까지 본다")
    void adminResponseRuleWalksSubtypes() {
        assertOnlyRuleFails(
                Rule.ADMIN_RESPONSE_PERSONAL_CONTACT,
                "violation.nfr11.sealed",
                "admin.api.AdminRecipientController$ByMail.email",
                "admin.api.AdminRecipientController$Circle.phone");
        assertThatThrownBy(() -> Rule.ADMIN_RESPONSE_PERSONAL_CONTACT.check("violation.nfr11.sealed"))
                .hasMessageNotContaining("ByName")
                .hasMessageNotContaining("radius");
    }

    @Test
    @DisplayName("[NFR-11] /api/admin 응답에서 Object·?·타입 변수·raw 제네릭·프로젝트 밖 타입·구현 없는 인터페이스처럼 필드를 알 수 없는 타입은 위반이다")
    void adminResponseRuleRejectsTypesWithUnknownFields() {
        assertOnlyRuleFails(
                Rule.ADMIN_RESPONSE_PERSONAL_CONTACT,
                "violation.nfr11.opaque",
                "admin.api.AdminOpaqueController$Envelope.payload",
                "admin.api.AdminOpaqueController.map",
                "admin.api.AdminOpaqueController.wildcard",
                "admin.api.AdminOpaqueController.variable",
                "admin.api.AdminOpaqueController.raw",
                "admin.api.AdminOpaqueController$Holder.task",
                "admin.api.AdminOpaqueController.open");
        assertThatThrownBy(() -> Rule.ADMIN_RESPONSE_PERSONAL_CONTACT.check("violation.nfr11.opaque"))
                .hasMessageNotContaining("AdminOpaqueController.safe")
                .hasMessageNotContaining("SafeRow");
    }

    @Test
    @DisplayName("[NFR-11] 예외 표에 올린 필드의 알 수 없는 타입은 넘기고, 표에 올리지 않은 것은 계속 위반이다")
    void adminResponseRuleSkipsExemptedFieldsOnly() {
        String payload = FIXTURE_PACKAGE + ".violation.nfr11.opaque.admin.api.AdminOpaqueController$Envelope.payload";
        var rule = ArchitectureRules.adminResponsesHidePersonalContactRule(
                FIXTURE_PACKAGE + ".violation.nfr11.opaque", Map.of(payload, "자유 형식 JSON이라 이름으로 볼 수 없다"));
        assertThatThrownBy(() -> rule.check(fixtureClasses))
                .isInstanceOf(AssertionError.class)
                .hasMessageNotContaining("Envelope.payload")
                .hasMessageContaining("AdminOpaqueController$Holder.task");
    }

    @Test
    @DisplayName("[NFR-11] 예외 표의 키가 어떤 위반에도 맞지 않으면 오래된 키라 실패한다")
    void adminResponseRuleRejectsStaleExemptions() {
        var rule = ArchitectureRules.adminResponsesHidePersonalContactRule(
                FIXTURE_PACKAGE + "." + COMPLIANT, Map.of("com.example.Gone.field", "지워진 필드"));
        assertThatThrownBy(() -> rule.check(fixtureClasses))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("com.example.Gone.field");
    }

    @Test
    @DisplayName("[ADR-012] common의 계층 없는 패키지와 계층 패키지 어디서든 @Scheduled나 ScheduledTaskRegistrar 등록은 위반이고, 모듈의 스케줄러는 허용한다")
    void commonSchedulerRuleRejectsSchedulersInCommon() {
        assertOnlyRuleFails(
                Rule.COMMON_NO_SCHEDULER,
                "violation.r14.common",
                "common.job.NightlyScheduler.run",
                "common.image.application.ImageScheduler");
        assertThatThrownBy(() -> Rule.COMMON_NO_SCHEDULER.check("violation.r14.common"))
                .hasMessageNotContaining("MemberCleanupScheduler");
    }

    @Test
    @DisplayName("[ADR-005] 기능 패키지 배치(C)에서 역할로 계층을 나누고 @ModuleApi 로 다른 모듈에 여는 구조는 모든 규칙을 통과한다")
    void featureLayoutCompliantStructurePassesAllRules() {
        for (Rule rule : Rule.values()) {
            assertThatCode(() -> rule.checkAt(C_FIXTURE_PACKAGE + "." + COMPLIANT))
                    .as(rule.name())
                    .doesNotThrowAnyException();
        }
    }

    @Test
    @DisplayName("[ADR-005] C 배치 모듈이 허용 목록에 없는 방향으로 의존하면 R1 위반이다")
    void featureLayoutModuleDependencyRuleRejectsForbiddenDirection() {
        assertOnlyRuleFailsInFeatureLayout(
                Rule.MODULE_DEPENDENCY,
                "violation.r1.direction",
                "spot.place.SpotService",
                "member.application.MemberLookup");
    }

    @Test
    @DisplayName("[ADR-005] C 배치 모듈의 @ModuleApi 가 없는 클래스는 application 역할이어도 다른 모듈이 쓰면 R2 위반이다")
    void featureLayoutCrossModuleAccessRuleRejectsClassesWithoutModuleApi() {
        assertOnlyRuleFailsInFeatureLayout(
                Rule.CROSS_MODULE_ACCESS,
                "violation.r2.internal",
                "trip.application.ReviewService",
                "spot.place.SpotQueryService",
                "spot.place.Spot>",
                "content.post.PostService");
    }

    @Test
    @DisplayName("[ADR-005] C 배치에서 @Entity·@Embeddable·역할 없는 클래스가 같은 모듈의 api·application·infra 역할에 의존하면 R3 위반이다")
    void featureLayoutDomainIndependenceRuleRejectsOutwardDependency() {
        assertOnlyRuleFailsInFeatureLayout(
                Rule.DOMAIN_INDEPENDENCE,
                "violation.r3.outward",
                "spot.place.Spot.<init>",
                "spot.place.SpotService",
                "spot.place.SpotNaming",
                "spot.place.SpotController",
                "spot.place.SpotAddress",
                "spot.place.SpotRow");
    }

    @Test
    @DisplayName("[ADR-005] C 배치에서 컨트롤러·*Response 가 *JpaRepository·*Row·저장소 포트를 쓰면 R4 위반이다")
    void featureLayoutApiPersistenceRuleRejectsPersistenceDependency() {
        assertOnlyRuleFailsInFeatureLayout(
                Rule.API_PERSISTENCE,
                "violation.r4.persistence",
                "spot.place.SpotController",
                "spot.place.SpotJpaRepository",
                "spot.place.SpotResponse",
                "spot.place.SpotRow",
                "spot.place.SpotQueryController",
                "spot.place.SpotRepository");
    }

    @Test
    @DisplayName("[ADR-005] C 배치에서 @Entity·*Client·역할 없는 클래스·컨트롤러의 @Transactional 은 R5 위반이다")
    void featureLayoutTransactionalPlacementRuleRejectsTransactionalOutsideApplication() {
        assertOnlyRuleFailsInFeatureLayout(
                Rule.TRANSACTIONAL_PLACEMENT,
                "violation.r5.misplaced",
                "spot.place.Spot.rename",
                "spot.place.SpotClient.call",
                "spot.place.SpotNaming",
                "spot.place.SpotController.show");
    }

    @Test
    @DisplayName("[ADR-005] C 배치의 public *Applier 는 R6 위반이다")
    void featureLayoutApplierVisibilityRuleRejectsPublicApplier() {
        assertOnlyRuleFailsInFeatureLayout(Rule.APPLIER_VISIBILITY, "violation.r6.exposed", "spot.place.SpotApplier");
    }

    @Test
    @DisplayName("[ADR-012] C 배치의 @Scheduled 메서드가 ScheduledJobRunner 를 거치지 않으면 R7 위반이다")
    void featureLayoutScheduledJobRuleRejectsSchedulerBypassingRunner() {
        assertOnlyRuleFailsInFeatureLayout(
                Rule.SCHEDULED_JOB_RUNNER, "violation.r7.bypass", "spot.place.SpotCleanupScheduler.cleanUp");
    }

    @Test
    @DisplayName("[ADR-005] C 배치에서 *Service 가 아니거나 가드가 없는 *Service 가 *Applier 를 부르면 R8 위반이다")
    void featureLayoutApplierCallerRuleRejectsUnguardedCallers() {
        assertOnlyRuleFailsInFeatureLayout(
                Rule.APPLIER_CALLER,
                "violation.r8.caller",
                "spot.place.SpotCleanupScheduler",
                "spot.place.SpotService");
    }

    @Test
    @DisplayName("[ADR-009] C 배치에서 *Service·@Service 가 *JpaRepository나 Spring Data 리포지토리를 쓰면 R9 위반이다")
    void featureLayoutApplicationJpaRepositoryRuleRejectsJpaRepositoryDependency() {
        assertOnlyRuleFailsInFeatureLayout(
                Rule.APPLICATION_JPA_REPOSITORY,
                "violation.r9.jpa",
                "spot.place.SpotService",
                "spot.place.SpotJpaRepository",
                "spot.place.SpotFinder",
                "spot.place.SpotStore");
    }

    @Test
    @DisplayName("[ADR-009] C 배치에서 *Client 가 구현하는 역할 없는 인터페이스의 이름이 Repository로 끝나지 않으면 R10 위반이다")
    void featureLayoutDomainPortRuleRejectsNonRepositoryPort() {
        assertOnlyRuleFailsInFeatureLayout(
                Rule.DOMAIN_PORT, "violation.r10.port", "spot.place.SpotGateway", "spot.place.SpotGatewayClient");
        assertThatThrownBy(() -> Rule.DOMAIN_PORT.checkAt(C_FIXTURE_PACKAGE + ".violation.r10.port"))
                .hasMessageNotContaining("SpotPolicy");
    }

    @Test
    @DisplayName("[ADR-005] C 배치에서 컨트롤러·*Response 가 common.storage·common.mail 을 쓰면 R11 위반이다")
    void featureLayoutApiExternalAdapterRuleRejectsStorageAndMailDependency() {
        assertOnlyRuleFailsInFeatureLayout(
                Rule.API_EXTERNAL_ADAPTER,
                "violation.r11.adapter",
                "spot.place.SpotController",
                "common.storage.ImageStorage",
                "spot.place.SpotNoticeResponse",
                "common.mail.MailSender");
    }

    @Test
    @DisplayName("[ADR-012] C 배치에서 ScheduledJobRunner 없이 ScheduledTaskRegistrar 에 작업을 등록하면 R12 위반이다")
    void featureLayoutScheduledTaskRegistrarRuleRejectsRegistrarBypassingRunner() {
        assertOnlyRuleFailsInFeatureLayout(
                Rule.SCHEDULED_TASK_REGISTRAR, "violation.r12.registrar", "spot.place.SpotTaskRegistrar");
    }

    @Test
    @DisplayName("[ADR-005] C 배치에서 now()·Clock.system*을 부르면 R13 위반이다")
    void featureLayoutNoImplicitSystemClockRuleRejectsDirectSystemClockRead() {
        assertOnlyRuleFailsInFeatureLayout(
                Rule.NO_IMPLICIT_SYSTEM_CLOCK,
                "violation.r13.now",
                "spot.place.SpotService",
                "spot.place.SpotClockFactory");
    }

    @Test
    @DisplayName(
            "[ADR-005] public 매퍼·Spring Data 저장소의 반환·타입 인자·매개변수·상속한 포트 메서드·타입 변수 경계·throws 에 public 이 아닌 타입이 있으면 프록시 시그니처 규칙 위반이다")
    void proxiedInterfaceRuleRejectsNonPublicTypesInPublicProxiedInterfaces() {
        String root = C_FIXTURE_PACKAGE + ".violation.r15.proxy";
        assertOnlyRuleFailsInFeatureLayout(
                Rule.PROXIED_INTERFACE_SIGNATURE,
                "violation.r15.proxy",
                "spot.place.SpotSearchMapper.selectCells(" + root + ".spot.place.SpotArea)",
                "spot.place.SpotCellRow",
                "spot.place.SpotSummaryRow$Badge",
                "spot.place.SpotRepository.findNear(double, double) 이(가) public 이 아닌 타입을 쓴다: " + root
                        + ".spot.place.Spot",
                "spot.place.SpotSearchMapper.selectLock(long) 이(가) public 이 아닌 타입을 쓴다: " + root
                        + ".spot.place.SpotLock",
                "spot.place.SpotSearchMapper.lockOrThrow(long) 이(가) public 이 아닌 타입을 쓴다: " + root
                        + ".spot.place.SpotLockedException");
        assertThatThrownBy(() -> Rule.PROXIED_INTERFACE_SIGNATURE.checkAt(root))
                .hasMessageNotContaining("selectSummary")
                .hasMessageNotContaining("countAll")
                .hasMessageNotContaining("cellOf")
                .hasMessageNotContaining("lockId")
                .hasMessageNotContaining("maxOf");
    }

    @Test
    @DisplayName("[NFR-11] C 배치의 /api/admin 응답에 email 필드가 있으면 위반이다")
    void featureLayoutAdminResponseRuleRejectsPersonalContactFields() {
        assertOnlyRuleFailsInFeatureLayout(
                Rule.ADMIN_RESPONSE_PERSONAL_CONTACT, "violation.nfr11.leak", "admin.audit.AuditEntryResponse.email");
    }

    @Test
    @DisplayName("[ADR-005] 다른 패키지가 쓰는 public 클래스와 package-private 클래스는 공개 범위 규칙을 통과한다")
    void visibilityRuleAcceptsClassesUsedOutsideTheirPackage() {
        assertThatCode(() -> publicClassesRule("compliant").check(fixtureClasses))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("[ADR-005] 자기 패키지에서만 쓰이거나 아무도 쓰지 않는 public 클래스는 공개 범위 규칙 위반이다")
    void visibilityRuleRejectsPublicClassesUsedOnlyInsideTheirPackage() {
        String root = FIXTURE_PACKAGE + ".visibility.violation.member.api.";
        assertThatThrownBy(() -> publicClassesRule("violation").check(fixtureClasses))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining(root + "LoginResponse")
                .hasMessageContaining(root + "UnusedConfig")
                .hasMessageNotContaining("LoginController")
                .hasMessageNotContaining("Packaged");
    }

    private static ArchRule publicClassesRule(String subRoot) {
        return ArchitectureRules.publicClassesAreUsedOutsideTheirPackageRule(
                FIXTURE_PACKAGE + ".visibility." + subRoot);
    }

    @ParameterizedTest
    @ValueSource(strings = {"email", "contactEmail", "phone_number", "memberCI", "ci", "PHONE", "emails"})
    @DisplayName("[NFR-11] 이름 토큰이 email·phone·contact·ci 이면 개인 연락 정보 필드로 본다")
    void personalContactNamesAreDetected(String fieldName) {
        assertThat(AdminResponseRules.isPersonalContactName(fieldName)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"city", "specificArea", "ciphertext", "social", "nickname", "id", "decimal"})
    @DisplayName("[NFR-11] ci·phone 철자가 단어 안에만 들어 있으면 개인 연락 정보 필드로 보지 않는다")
    void wordsContainingTheLettersAreNotDetected(String fieldName) {
        assertThat(AdminResponseRules.isPersonalContactName(fieldName)).isFalse();
    }

    private static final Map<String, Map<String, Set<String>>> DEMO_FLOWS =
            Map.of("trust", Map.of("DEMO_PING", Set.of("member")));

    @Test
    @DisplayName("[ADR-005] 표와 처리기·기록하는 코드가 모두 맞으면 이벤트 흐름 규칙을 통과한다")
    void eventFlowRuleAcceptsMatchingTable() {
        assertThatCode(() -> eventFlowCheck("compliant")).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("[ADR-005] 처리기가 표에 없는 이벤트를 받도록 바뀌면 이벤트 흐름 규칙 위반이다")
    void eventFlowRuleRejectsHandlerAcceptingEventOutsideTable() {
        assertThatThrownBy(() -> eventFlowCheck("violation.e1.handler"))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("이벤트 DEMO_OTHER 을(를) 처리하는 모듈이 표와 다르다")
                .hasMessageContaining("표: [], 처리기: [member]")
                .hasMessageContaining("선언된 이벤트 DEMO_OTHER 이(가) ALLOWED_EVENT_FLOWS 표에 없다");
    }

    @Test
    @DisplayName("[ADR-005] 표에 없는 모듈이 이벤트 이름을 쓰면 이벤트 흐름 규칙 위반이다")
    void eventFlowRuleRejectsUnlistedModuleUsingEvent() {
        assertThatThrownBy(() -> eventFlowCheck("violation.e2.producer"))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("이벤트 DEMO_PING 을(를) 코드에서 쓰는 모듈이 표와 다르다")
                .hasMessageContaining("코드: [basecamp, member, trust]");
    }

    @Test
    @DisplayName("[ADR-005] 처리기가 이벤트 이름을 필드에 들고 있어 읽을 수 없으면 이벤트 흐름 규칙 위반이다")
    void eventFlowRuleRejectsHandlerWhoseEventTypesCannotBeRead() {
        assertThatThrownBy(() -> eventFlowCheck("violation.e3.unreadable"))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("PingHandler 의 eventTypes() 를 생성자 없이 읽지 못한다");
    }

    private static void eventFlowCheck(String subRoot) {
        EventFlowRules.eventFlowRule(FIXTURE_PACKAGE + "." + subRoot, DEMO_FLOWS)
                .check(fixtureClasses);
    }

    private static void assertOnlyRuleFails(Rule failing, String subRoot, String... expectedFixtures) {
        assertOnlyRuleFailsAt(failing, FIXTURE_PACKAGE + "." + subRoot, expectedFixtures);
    }

    private static void assertOnlyRuleFailsInFeatureLayout(Rule failing, String subRoot, String... expectedFixtures) {
        assertOnlyRuleFailsAt(failing, C_FIXTURE_PACKAGE + "." + subRoot, expectedFixtures);
    }

    private static void assertOnlyRuleFailsAt(Rule failing, String root, String... expectedFixtures) {
        for (Rule rule : Rule.values()) {
            if (rule != failing) {
                assertThatCode(() -> rule.checkAt(root)).as(rule.name()).doesNotThrowAnyException();
            }
        }
        var thrown = assertThatThrownBy(() -> failing.checkAt(root)).isInstanceOf(AssertionError.class);
        for (String fixture : expectedFixtures) {
            thrown.hasMessageContaining(root + "." + fixture);
        }
    }
}
