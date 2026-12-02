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

    // 배치와 상관없는 관리자 응답·공개 범위·이벤트 흐름 픽스처다. 스프링 스테레오타입을 달지 않아 앱 스캔에 걸리지 않는다.
    private static final String FIXTURE_PACKAGE = "com.moewadeul.common.architecture.fixture";
    private static final String COMPLIANT = "compliant";
    // 앱의 컴포넌트·엔티티·매퍼 스캔이 com.moewadeul 아래를 모두 읽으므로, @Service·@Entity·@Mapper 를 단 픽스처는 그 밖에 둔다.
    private static final String LAYERED_FIXTURE_PACKAGE = "archfixture.layered";

    private static JavaClasses fixtureClasses;

    private enum Rule {
        LAYER_PLACEMENT(ArchitectureRules::layerPlacementRule),
        MODULE_DEPENDENCY(ArchitectureRules::moduleDependencyRule),
        FEATURE_CYCLE(ArchitectureRules::featureCycleRule),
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
        COMMON_CLASSIFIED(ArchitectureRules::commonPackageClassificationRule),
        COMMON_NO_TABLES(ArchitectureRules::commonOwnsNoTablesRule),
        SHARED_KERNEL_VALUES(ArchitectureRules::sharedKernelHoldsOnlyValuesRule),
        SHARED_KERNEL_SHARED(ArchitectureRules::sharedKernelIsSharedRule),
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
        fixtureClasses = new ClassFileImporter().importPackages(FIXTURE_PACKAGE, LAYERED_FIXTURE_PACKAGE);
    }

    @Test
    @DisplayName("[NFR-11] /api/admin 응답에서 중첩 record와 컬렉션 안까지 따라가 email·phone·contact·ci 이름 필드를 찾는다")
    void adminResponseRuleRejectsPersonalContactFields() {
        assertOnlyRuleFails(
                Rule.ADMIN_RESPONSE_PERSONAL_CONTACT,
                "violation.nfr11.leak",
                "admin.console.domain.ContactBlock.phoneNumber",
                "admin.console.domain.AdminSanctionController$SanctionDetail.memberCI",
                "admin.console.presentation.AdminJoinedController$LedgerRow.contact",
                "admin.console.domain.AdminSanctionController$ArrayRow.phone");
        assertThatThrownBy(() -> Rule.ADMIN_RESPONSE_PERSONAL_CONTACT.check("violation.nfr11.leak"))
                .hasMessageNotContaining("ProfileResponse");
    }

    @Test
    @DisplayName("[NFR-11] /api/admin 응답이 sealed 인터페이스면 허용된 하위 타입의 필드까지, 열린 인터페이스면 구현 타입의 필드까지 본다")
    void adminResponseRuleWalksSubtypes() {
        assertOnlyRuleFails(
                Rule.ADMIN_RESPONSE_PERSONAL_CONTACT,
                "violation.nfr11.sealed",
                "admin.console.presentation.AdminRecipientController$ByMail.email",
                "admin.console.presentation.AdminRecipientController$Circle.phone");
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
                "admin.console.presentation.AdminOpaqueController$Envelope.payload",
                "admin.console.presentation.AdminOpaqueController.map",
                "admin.console.presentation.AdminOpaqueController.wildcard",
                "admin.console.presentation.AdminOpaqueController.variable",
                "admin.console.presentation.AdminOpaqueController.raw",
                "admin.console.presentation.AdminOpaqueController$Holder.task",
                "admin.console.presentation.AdminOpaqueController.open");
        assertThatThrownBy(() -> Rule.ADMIN_RESPONSE_PERSONAL_CONTACT.check("violation.nfr11.opaque"))
                .hasMessageNotContaining("AdminOpaqueController.safe")
                .hasMessageNotContaining("SafeRow");
    }

    @Test
    @DisplayName("[NFR-11] 예외 표에 올린 필드의 알 수 없는 타입은 넘기고, 표에 올리지 않은 것은 계속 위반이다")
    void adminResponseRuleSkipsExemptedFieldsOnly() {
        String payload = FIXTURE_PACKAGE
                + ".violation.nfr11.opaque.admin.console.presentation.AdminOpaqueController$Envelope.payload";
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
                LAYERED_FIXTURE_PACKAGE + "." + COMPLIANT, Map.of("com.example.Gone.field", "지워진 필드"));
        assertThatThrownBy(() -> rule.check(fixtureClasses))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("com.example.Gone.field");
    }

    @Test
    @DisplayName("[ADR-005] 클래스를 역할에 맞는 계층 패키지에 두고 @ModuleApi 로 다른 모듈에 열고, 같은 모듈의 기능끼리 한 방향으로 의존하는 구조는 모든 규칙을 통과한다")
    void compliantStructurePassesAllRules() {
        for (Rule rule : Rule.values()) {
            assertThatCode(() -> rule.checkAt(LAYERED_FIXTURE_PACKAGE + "." + COMPLIANT))
                    .as(rule.name())
                    .doesNotThrowAnyException();
        }
    }

    @Test
    @DisplayName("[ADR-005] 계층 패키지 밖에 있거나 역할과 다른 계층 패키지에 있는 모듈 클래스는 배치 규칙 위반이고, common 은 보지 않는다")
    void layerPlacementRuleRejectsMisplacedClasses() {
        assertOnlyRuleFailsInLayeredLayout(
                Rule.LAYER_PLACEMENT,
                "violation.r0.placement",
                "spot.place.SpotNaming",
                "spot.place.domain.SpotController",
                "spot.place.application.SpotRow",
                "spot.place.domain.detail.SpotDetail");
        assertThatThrownBy(() -> Rule.LAYER_PLACEMENT.checkAt(LAYERED_FIXTURE_PACKAGE + ".violation.r0.placement"))
                .hasMessageNotContaining("common.web")
                .hasMessageNotContaining("SpotService");
    }

    @Test
    @DisplayName("[ADR-005] 같은 모듈의 두 기능 패키지가 서로를 쓰면 순환 규칙 위반이고")
    void featureCycleRuleRejectsCyclesBetweenFeatures() {
        String root = LAYERED_FIXTURE_PACKAGE + ".violation.r16.cycle";
        assertOnlyRuleFailsAt(Rule.FEATURE_CYCLE, root);
        assertThatThrownBy(() -> Rule.FEATURE_CYCLE.checkAt(root))
                .hasMessageContaining("[spot.map, spot.place]")
                .hasMessageContaining("spot.map -> spot.place")
                .hasMessageContaining("spot.place -> spot.map");
    }

    @Test
    @DisplayName("[ADR-005] 세 기능이 한 바퀴로 이어진 간접 순환도 순환 규칙 위반이다")
    void featureCycleRuleRejectsIndirectCycles() {
        String root = LAYERED_FIXTURE_PACKAGE + ".violation.r16.indirect";
        assertOnlyRuleFailsAt(Rule.FEATURE_CYCLE, root);
        assertThatThrownBy(() -> Rule.FEATURE_CYCLE.checkAt(root))
                .hasMessageContaining("[spot.detail, spot.map, spot.place]");
    }

    @Test
    @DisplayName("[ADR-005] 모듈이 허용 목록에 없는 방향으로 의존하면 R1 위반이다")
    void moduleDependencyRuleRejectsForbiddenDirection() {
        assertOnlyRuleFailsInLayeredLayout(
                Rule.MODULE_DEPENDENCY,
                "violation.r1.direction",
                "weather.place.application.SpotService",
                "member.account.domain.MemberLookup");
    }

    @Test
    @DisplayName("[ADR-005] common이 도메인 모듈에 의존하면 @ModuleApi 클래스여도 R1 위반이다")
    void moduleDependencyRuleRejectsCommonDependingOnModule() {
        assertOnlyRuleFailsInLayeredLayout(
                Rule.MODULE_DEPENDENCY,
                "violation.r1.common",
                "common.web.Util",
                "member.account.application.MemberService");
    }

    @Test
    @DisplayName("[ADR-005] 등록되지 않은 모듈의 클래스는 R1 위반이다")
    void moduleDependencyRuleRejectsUnregisteredModule() {
        assertOnlyRuleFailsInLayeredLayout(
                Rule.MODULE_DEPENDENCY, "violation.r1.unregistered", "billing.invoice.application.InvoiceService");
    }

    @Test
    @DisplayName("[ADR-005] 모듈의 @ModuleApi 가 없는 클래스는 application 계층이어도 다른 모듈이 쓰면 R2 위반이다")
    void crossModuleAccessRuleRejectsClassesWithoutModuleApi() {
        assertOnlyRuleFailsInLayeredLayout(
                Rule.CROSS_MODULE_ACCESS,
                "violation.r2.internal",
                "trip.solo.application.ReviewService",
                "spot.place.application.SpotQueryService",
                "spot.place.domain.Spot>",
                "content.post.application.PostService");
    }

    @Test
    @DisplayName(
            "[ADR-005] @Entity·@Embeddable·역할 없는 클래스가 같은 모듈의 presentation·application·infrastructure 계층에 의존하면 R3 위반이다")
    void domainIndependenceRuleRejectsOutwardDependency() {
        assertOnlyRuleFailsInLayeredLayout(
                Rule.DOMAIN_INDEPENDENCE,
                "violation.r3.outward",
                "spot.place.domain.Spot.<init>",
                "spot.place.application.SpotService",
                "spot.place.domain.SpotNaming",
                "spot.place.presentation.SpotController",
                "spot.place.domain.SpotAddress",
                "spot.place.infrastructure.SpotRow");
    }

    @Test
    @DisplayName("[ADR-005] 모듈의 @Entity가 common의 application 역할에 의존하면 R3 위반이고, common 안의 의존은 출발점이 common이라 보지 않는다")
    void domainIndependenceRuleRejectsDependencyOnCommonOuterRoles() {
        String root = LAYERED_FIXTURE_PACKAGE + ".violation.r3.common";
        assertOnlyRuleFailsInLayeredLayout(
                Rule.DOMAIN_INDEPENDENCE,
                "violation.r3.common",
                "spot.place.domain.Spot.<init>",
                "common.storage.MediaUploadService");
        assertThatThrownBy(() -> Rule.DOMAIN_INDEPENDENCE.checkAt(root))
                .hasMessageNotContaining(root + ".common.storage.Media.<init>");
    }

    @Test
    @DisplayName("[ADR-005] 컨트롤러·*Response 가 *JpaRepository·*Row·저장소 포트를 쓰면 R4 위반이다")
    void apiPersistenceRuleRejectsPersistenceDependency() {
        assertOnlyRuleFailsInLayeredLayout(
                Rule.API_PERSISTENCE,
                "violation.r4.persistence",
                "spot.place.presentation.SpotController",
                "spot.place.infrastructure.SpotJpaRepository",
                "spot.place.presentation.SpotResponse",
                "spot.place.infrastructure.SpotRow",
                "spot.place.presentation.SpotQueryController",
                "spot.place.domain.SpotRepository");
    }

    @Test
    @DisplayName("[ADR-005] 컨트롤러가 common의 infra 역할이나 이름이 저장소답지 않은 Spring Data 리포지토리를 쓰면 R4 위반이다")
    void apiPersistenceRuleRejectsCommonInfraAndUnnamedSpringData() {
        assertOnlyRuleFailsInLayeredLayout(
                Rule.API_PERSISTENCE,
                "violation.r4.common",
                "spot.place.presentation.SpotController",
                "common.batch.MediaRow",
                "spot.place.presentation.SpotPhotoController",
                "spot.place.infrastructure.SpotPhotoStore");
    }

    @Test
    @DisplayName(
            "[ADR-005] @Entity·*Client·역할 없는 클래스·컨트롤러의 @Transactional, 그것을 단 메타 애너테이션, application 역할이어도 common 의 @Transactional 은 R5 위반이다")
    void transactionalPlacementRuleRejectsTransactionalOutsideApplication() {
        assertOnlyRuleFailsInLayeredLayout(
                Rule.TRANSACTIONAL_PLACEMENT,
                "violation.r5.misplaced",
                "spot.place.domain.Spot.rename",
                "spot.place.infrastructure.SpotClient.call",
                "spot.place.domain.SpotNaming",
                "spot.place.presentation.SpotController.show",
                "spot.place.domain.SpotTransaction",
                "spot.place.domain.SpotEditor",
                "common.storage.MediaUploadService.upload");
    }

    @Test
    @DisplayName("[ADR-005] public *Applier 는 R6 위반이다")
    void applierVisibilityRuleRejectsPublicApplier() {
        assertOnlyRuleFailsInLayeredLayout(
                Rule.APPLIER_VISIBILITY, "violation.r6.exposed", "spot.place.application.SpotApplier");
    }

    @Test
    @DisplayName("[ADR-012] @Scheduled·@Schedules 메서드가 run·runCountingFailures 를 부르지 않으면 R7 위반이다")
    void scheduledJobRuleRejectsSchedulerBypassingRunner() {
        assertOnlyRuleFailsInLayeredLayout(
                Rule.SCHEDULED_JOB_RUNNER,
                "violation.r7.bypass",
                "spot.place.application.SpotCleanupScheduler.cleanUp",
                "spot.place.application.SpotRegisterOnlyScheduler.cleanUp",
                "spot.place.application.SpotMultiScheduleScheduler.cleanUp");
    }

    @Test
    @DisplayName("[ADR-005] *Service 가 아니거나 가드가 없는 *Service 가 *Applier 를 부르면 R8 위반이다")
    void applierCallerRuleRejectsUnguardedCallers() {
        assertOnlyRuleFailsInLayeredLayout(
                Rule.APPLIER_CALLER,
                "violation.r8.caller",
                "spot.place.application.SpotCleanupScheduler",
                "spot.place.application.SpotService");
    }

    @Test
    @DisplayName("[ADR-009] *Service·@Service 가 *JpaRepository나 Spring Data 리포지토리를 쓰면 R9 위반이다")
    void applicationJpaRepositoryRuleRejectsJpaRepositoryDependency() {
        assertOnlyRuleFailsInLayeredLayout(
                Rule.APPLICATION_JPA_REPOSITORY,
                "violation.r9.jpa",
                "spot.place.application.SpotService",
                "spot.place.infrastructure.SpotJpaRepository",
                "spot.place.application.SpotFinder",
                "spot.place.infrastructure.SpotStore");
    }

    @Test
    @DisplayName("[ADR-009] *Client 가 구현하는 역할 없는 인터페이스의 이름이 Repository로 끝나지 않으면 R10 위반이다")
    void domainPortRuleRejectsNonRepositoryPort() {
        assertOnlyRuleFailsInLayeredLayout(
                Rule.DOMAIN_PORT,
                "violation.r10.port",
                "spot.place.domain.SpotGateway",
                "spot.place.infrastructure.SpotGatewayClient");
        assertThatThrownBy(() -> Rule.DOMAIN_PORT.checkAt(LAYERED_FIXTURE_PACKAGE + ".violation.r10.port"))
                .hasMessageNotContaining("SpotPolicy");
    }

    @Test
    @DisplayName("[ADR-005] 컨트롤러·*Response 가 common.storage·common.mail 을 쓰면 R11 위반이다")
    void apiExternalAdapterRuleRejectsStorageAndMailDependency() {
        assertOnlyRuleFailsInLayeredLayout(
                Rule.API_EXTERNAL_ADAPTER,
                "violation.r11.adapter",
                "spot.place.presentation.SpotController",
                "common.storage.ImageStorage",
                "spot.place.presentation.SpotNoticeResponse",
                "common.mail.MailSender");
    }

    @Test
    @DisplayName("[ADR-012] ScheduledJobRunner 를 거치지 않거나 register 만 부르고 ScheduledTaskRegistrar 에 작업을 등록하면 R12 위반이다")
    void scheduledTaskRegistrarRuleRejectsRegistrarBypassingRunner() {
        assertOnlyRuleFailsInLayeredLayout(
                Rule.SCHEDULED_TASK_REGISTRAR,
                "violation.r12.registrar",
                "spot.place.domain.SpotTaskRegistrar",
                "spot.place.domain.SpotRegisterOnlyRegistrar");
    }

    @Test
    @DisplayName("[ADR-005] now()·Clock.system*을 부르면 R13 위반이다")
    void noImplicitSystemClockRuleRejectsDirectSystemClockRead() {
        assertOnlyRuleFailsInLayeredLayout(
                Rule.NO_IMPLICIT_SYSTEM_CLOCK,
                "violation.r13.now",
                "spot.place.application.SpotService",
                "spot.place.domain.SpotClockFactory");
    }

    @Test
    @DisplayName("[ADR-012] common의 어느 패키지든 @Scheduled나 ScheduledTaskRegistrar 등록은 위반이고, 모듈의 스케줄러는 허용한다")
    void commonSchedulerRuleRejectsSchedulersInCommon() {
        assertOnlyRuleFailsInLayeredLayout(
                Rule.COMMON_NO_SCHEDULER,
                "violation.r14.common",
                "common.scheduling.NightlyScheduler.run",
                "common.storage.ImageScheduler");
        assertThatThrownBy(() -> Rule.COMMON_NO_SCHEDULER.checkAt(LAYERED_FIXTURE_PACKAGE + ".violation.r14.common"))
                .hasMessageNotContaining("SpotCleanupScheduler");
    }

    @Test
    @DisplayName(
            "[ADR-005] public 매퍼·Spring Data 저장소의 반환·타입 인자·매개변수·상속한 포트 메서드·타입 변수 경계·throws 에 public 이 아닌 타입이 있으면 프록시 시그니처 규칙 위반이다")
    void proxiedInterfaceRuleRejectsNonPublicTypesInPublicProxiedInterfaces() {
        String root = LAYERED_FIXTURE_PACKAGE + ".violation.r15.proxy";
        assertOnlyRuleFailsInLayeredLayout(
                Rule.PROXIED_INTERFACE_SIGNATURE,
                "violation.r15.proxy",
                "spot.place.infrastructure.SpotSearchMapper.selectCells(" + root
                        + ".spot.place.infrastructure.SpotAreaRow)",
                "spot.place.infrastructure.SpotCellRow",
                "spot.place.infrastructure.SpotSummaryRow$Badge",
                "spot.place.domain.SpotRepository.findNear(double, double) 이(가) public 이 아닌 타입을 쓴다: " + root
                        + ".spot.place.domain.Spot",
                "spot.place.infrastructure.SpotSearchMapper.selectLock(long) 이(가) public 이 아닌 타입을 쓴다: " + root
                        + ".spot.place.infrastructure.SpotLockRow",
                "spot.place.infrastructure.SpotSearchMapper.lockOrThrow(long) 이(가) public 이 아닌 타입을 쓴다: " + root
                        + ".spot.place.infrastructure.SpotLockRow$Locked");
        assertThatThrownBy(() -> Rule.PROXIED_INTERFACE_SIGNATURE.checkAt(root))
                .hasMessageNotContaining("selectSummary")
                .hasMessageNotContaining("countAll")
                .hasMessageNotContaining("cellOf")
                .hasMessageNotContaining("lockId")
                .hasMessageNotContaining("maxOf");
    }

    @Test
    @DisplayName("[NFR-11] /api/admin 응답에 email 필드가 있으면 위반이다")
    void adminResponseRuleRejectsPersonalContactFieldsInLayeredModule() {
        assertOnlyRuleFailsInLayeredLayout(
                Rule.ADMIN_RESPONSE_PERSONAL_CONTACT,
                "violation.nfr11.leak",
                "admin.audit.presentation.AuditEntryResponse.email");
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
        assertThatCode(() -> eventFlowCheck("event.compliant")).doesNotThrowAnyException();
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

    @Test
    @DisplayName("[ADR-005] 표에서 구독 모듈이 비어 있는 이벤트는 기록하면 트랜잭션이 되돌아가므로 이벤트 흐름 규칙 위반이다")
    void eventFlowRuleRejectsEventWithoutSubscriber() {
        assertThatThrownBy(() -> EventFlowRules.eventFlowRule(
                                FIXTURE_PACKAGE + ".violation.e4.nosubscriber",
                                Map.of("trust", Map.of("DEMO_PING", Set.of())))
                        .check(fixtureClasses))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("이벤트 DEMO_PING 을(를) 구독하는 모듈이 표에 없다");
    }

    private static void eventFlowCheck(String subRoot) {
        EventFlowRules.eventFlowRule(FIXTURE_PACKAGE + "." + subRoot, DEMO_FLOWS)
                .check(fixtureClasses);
    }

    @Test
    @DisplayName("[ADR-005] 기술 패키지 표와 공유 커널 표 어디에도 없는 common 하위 패키지는 위반이다")
    void commonPackageClassificationRuleRejectsUnlistedPackages() {
        assertOnlyRuleFailsInLayeredLayout(
                Rule.COMMON_CLASSIFIED, "violation.b1.unclassified", "common.helpers.Helper");
    }

    @Test
    @DisplayName("[ADR-005] common 에 엔티티가 있으면 위반이다")
    void commonOwnsNoTablesRuleRejectsEntities() {
        assertOnlyRuleFailsInLayeredLayout(Rule.COMMON_NO_TABLES, "violation.b2.table", "common.storage.StoredFile");
    }

    @Test
    @DisplayName("[ADR-005] 공유 커널에 스프링 빈이 있으면 위반이다")
    void sharedKernelRuleRejectsBeans() {
        assertOnlyRuleFailsInLayeredLayout(
                Rule.SHARED_KERNEL_VALUES, "violation.b3.kernelbean", "common.event.EventRelay");
    }

    @Test
    @DisplayName("[ADR-005] 한 모듈만 쓰는 공유 커널 클래스는 위반이다")
    void sharedKernelSharedRuleRejectsSingleUser() {
        assertOnlyRuleFailsInLayeredLayout(Rule.SHARED_KERNEL_SHARED, "violation.b4.single", "common.profile.Tier");
    }

    @Test
    @DisplayName("[ADR-005] 허용된 모듈 의존 표 자체에 순환이 없다")
    void allowedModuleDependenciesHaveNoCycle() {
        Map<String, Integer> state = new java.util.HashMap<>();
        for (String module : ArchitectureRules.ALLOWED_DEPENDENCIES.keySet()) {
            assertThat(findCycle(module, state, new java.util.ArrayDeque<>()))
                    .as("허용 의존 순환")
                    .isEmpty();
        }
    }

    private static java.util.Optional<String> findCycle(
            String module, Map<String, Integer> state, java.util.Deque<String> path) {
        if (state.getOrDefault(module, 0) == 2) {
            return java.util.Optional.empty();
        }
        if (state.getOrDefault(module, 0) == 1) {
            return java.util.Optional.of(path + " -> " + module);
        }
        state.put(module, 1);
        path.addLast(module);
        for (String next : ArchitectureRules.ALLOWED_DEPENDENCIES.getOrDefault(module, Set.of())) {
            var cycle = findCycle(next, state, path);
            if (cycle.isPresent()) {
                return cycle;
            }
        }
        path.removeLast();
        state.put(module, 2);
        return java.util.Optional.empty();
    }

    private static void assertOnlyRuleFails(Rule failing, String subRoot, String... expectedFixtures) {
        assertOnlyRuleFailsAt(failing, FIXTURE_PACKAGE + "." + subRoot, expectedFixtures);
    }

    private static void assertOnlyRuleFailsInLayeredLayout(Rule failing, String subRoot, String... expectedFixtures) {
        assertOnlyRuleFailsAt(failing, LAYERED_FIXTURE_PACKAGE + "." + subRoot, expectedFixtures);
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
