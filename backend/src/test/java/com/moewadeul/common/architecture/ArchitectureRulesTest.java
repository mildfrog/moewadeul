package com.moewadeul.common.architecture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.modulith.core.ApplicationModules;

class ArchitectureRulesTest {

    // 배치와 상관없는 관리자 응답 픽스처다. 스프링 스테레오타입을 달지 않아 앱 스캔에 걸리지 않는다.
    private static final String FIXTURE_PACKAGE = "com.moewadeul.common.architecture.fixture";
    private static final String COMPLIANT = "compliant";
    // 앱의 컴포넌트·엔티티·매퍼 스캔이 com.moewadeul 아래를 모두 읽으므로, @Service·@Entity·@Mapper 를 단 픽스처는 그 밖에 둔다.
    private static final String LAYERED_FIXTURE_PACKAGE = "archfixture.layered";
    private static final String MODULITH_FIXTURE_PACKAGE = "archfixture.modulith";

    private static JavaClasses fixtureClasses;

    private enum Rule {
        LAYER_PACKAGES(ArchitectureRules::layerPackagesRule),
        LAYER_ROLES(ArchitectureRules::layerRolesRule),
        LAYER_DEPENDENCIES(ArchitectureRules::layerDependenciesRule),
        FEATURE_CYCLE(ArchitectureRules::featureCycleRule),
        TRANSACTIONAL_PLACEMENT(ArchitectureRules::transactionalPlacementRule),
        SCHEDULED_JOB_RUNNER(ArchitectureRules::scheduledJobsRunThroughRunnerRule),
        APPLICATION_JPA_REPOSITORY(ArchitectureRules::applicationJpaRepositoryRule),
        NO_IMPLICIT_SYSTEM_CLOCK(ArchitectureRules::noImplicitSystemClockRule),
        COMMON_NO_TABLES(ArchitectureRules::commonOwnsNoTablesRule),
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
    @DisplayName("/api/admin 응답에서 중첩 record와 컬렉션 안까지 따라가 개인 연락 정보 이름의 필드를 찾는다")
    void adminResponseRuleRejectsPersonalContactFields() {
        assertOnlyRuleFails(
                Rule.ADMIN_RESPONSE_PERSONAL_CONTACT,
                "violation.admin.leak",
                "admin.console.domain.ContactBlock.phoneNumber",
                "admin.console.domain.AdminSanctionController$SanctionDetail.memberCI",
                "admin.console.presentation.AdminJoinedController$LedgerRow.contact",
                "admin.console.domain.AdminSanctionController$ArrayRow.phone");
        assertThatThrownBy(() -> Rule.ADMIN_RESPONSE_PERSONAL_CONTACT.check("violation.admin.leak"))
                .hasMessageNotContaining("ProfileResponse");
    }

    @Test
    @DisplayName("/api/admin 응답이 sealed 인터페이스면 허용된 하위 타입의 필드까지, 열린 인터페이스면 구현 타입의 필드까지 본다")
    void adminResponseRuleWalksSubtypes() {
        assertOnlyRuleFails(
                Rule.ADMIN_RESPONSE_PERSONAL_CONTACT,
                "violation.admin.sealed",
                "admin.console.presentation.AdminRecipientController$ByMail.email",
                "admin.console.presentation.AdminRecipientController$Circle.phone");
        assertThatThrownBy(() -> Rule.ADMIN_RESPONSE_PERSONAL_CONTACT.check("violation.admin.sealed"))
                .hasMessageNotContaining("ByName")
                .hasMessageNotContaining("radius");
    }

    @Test
    @DisplayName("/api/admin 응답에서 Object·?·타입 변수·raw 제네릭·프로젝트 밖 타입·구현 없는 인터페이스처럼 필드를 알 수 없는 타입은 위반이다")
    void adminResponseRuleRejectsTypesWithUnknownFields() {
        assertOnlyRuleFails(
                Rule.ADMIN_RESPONSE_PERSONAL_CONTACT,
                "violation.admin.opaque",
                "admin.console.presentation.AdminOpaqueController$Envelope.payload",
                "admin.console.presentation.AdminOpaqueController.map",
                "admin.console.presentation.AdminOpaqueController.wildcard",
                "admin.console.presentation.AdminOpaqueController.variable",
                "admin.console.presentation.AdminOpaqueController.raw",
                "admin.console.presentation.AdminOpaqueController$Holder.task",
                "admin.console.presentation.AdminOpaqueController.open");
        assertThatThrownBy(() -> Rule.ADMIN_RESPONSE_PERSONAL_CONTACT.check("violation.admin.opaque"))
                .hasMessageNotContaining("AdminOpaqueController.safe")
                .hasMessageNotContaining("SafeRow");
    }

    @Test
    @DisplayName("예외 표에 올린 필드의 알 수 없는 타입은 넘기고, 표에 올리지 않은 것은 계속 위반이다")
    void adminResponseRuleSkipsExemptedFieldsOnly() {
        String payload = FIXTURE_PACKAGE
                + ".violation.admin.opaque.admin.console.presentation.AdminOpaqueController$Envelope.payload";
        var rule = ArchitectureRules.adminResponsesHidePersonalContactRule(
                FIXTURE_PACKAGE + ".violation.admin.opaque", Map.of(payload, "자유 형식 JSON이라 이름으로 볼 수 없다"));
        assertThatThrownBy(() -> rule.check(fixtureClasses))
                .isInstanceOf(AssertionError.class)
                .hasMessageNotContaining("Envelope.payload")
                .hasMessageContaining("AdminOpaqueController$Holder.task");
    }

    @Test
    @DisplayName("예외 표의 키가 어떤 위반에도 맞지 않으면 오래된 키라 실패한다")
    void adminResponseRuleRejectsStaleExemptions() {
        var rule = ArchitectureRules.adminResponsesHidePersonalContactRule(
                LAYERED_FIXTURE_PACKAGE + "." + COMPLIANT, Map.of("com.example.Gone.field", "지워진 필드"));
        assertThatThrownBy(() -> rule.check(fixtureClasses))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("com.example.Gone.field");
    }

    @Test
    @DisplayName("클래스를 역할에 맞는 계층 패키지에 두고, 계층 의존 방향을 지키고, 기능끼리 순환하지 않는 구조는 모든 규칙을 통과한다")
    void compliantStructurePassesAllRules() {
        for (Rule rule : Rule.values()) {
            assertThatCode(() -> rule.checkAt(LAYERED_FIXTURE_PACKAGE + "." + COMPLIANT))
                    .as(rule.name())
                    .doesNotThrowAnyException();
        }
    }

    @Test
    @DisplayName("계층 패키지 밖이나 계층 패키지의 하위 패키지에 있는 모듈 클래스는 위반이고, common 은 보지 않는다")
    void layerPackagesRuleRejectsClassesOutsideLayerPackages() {
        assertOnlyRuleFailsInLayeredLayout(
                Rule.LAYER_PACKAGES,
                "violation.layer.placement",
                "spot.place.SpotNaming",
                "spot.place.domain.detail.SpotDetail");
        assertThatThrownBy(() -> Rule.LAYER_PACKAGES.checkAt(LAYERED_FIXTURE_PACKAGE + ".violation.layer.placement"))
                .hasMessageNotContaining("common.web")
                .hasMessageNotContaining("SpotService");
    }

    @Test
    @DisplayName(
            "컨트롤러·@ControllerAdvice 가 presentation 밖에, @Service 가 application 밖에, @Entity·@Embeddable·@MappedSuperclass 가 domain 밖에, 매퍼·@Repository 가 infrastructure 밖에 있거나, 필요한 메서드만 선언한 저장소가 domain 밖에, 메서드를 통째로 여는 저장소가 infrastructure 밖에 있으면 위반이다")
    void layerRolesRuleRejectsClassesInWrongLayer() {
        assertOnlyRuleFailsInLayeredLayout(
                Rule.LAYER_ROLES,
                "violation.layer.roles",
                "spot.place.domain.SpotController",
                "spot.place.domain.SpotAdvice",
                "spot.place.domain.SpotLookup",
                "spot.place.application.SpotSnapshot",
                "spot.place.application.SpotAddress",
                "spot.place.application.SpotAuditBase",
                "spot.place.application.SpotMapper",
                "spot.place.domain.SpotRepositoryImpl",
                "spot.place.domain.SpotRepository",
                "spot.place.domain.SpotPageRepository",
                "spot.place.infrastructure.SpotStore");
        assertThatThrownBy(() -> Rule.LAYER_ROLES.checkAt(LAYERED_FIXTURE_PACKAGE + ".violation.layer.roles"))
                .hasMessageNotContaining("application.SpotService");
    }

    @Test
    @DisplayName("두 기능 패키지가 서로를 쓰면 순환 규칙 위반이다")
    void featureCycleRuleRejectsCyclesBetweenFeatures() {
        String root = LAYERED_FIXTURE_PACKAGE + ".violation.cycle.direct";
        assertOnlyRuleFailsAt(Rule.FEATURE_CYCLE, root);
        assertThatThrownBy(() -> Rule.FEATURE_CYCLE.checkAt(root))
                .hasMessageContaining("spot.map")
                .hasMessageContaining("spot.place");
    }

    @Test
    @DisplayName("세 기능이 한 바퀴로 이어진 간접 순환도 순환 규칙 위반이다")
    void featureCycleRuleRejectsIndirectCycles() {
        String root = LAYERED_FIXTURE_PACKAGE + ".violation.cycle.indirect";
        assertOnlyRuleFailsAt(Rule.FEATURE_CYCLE, root);
        assertThatThrownBy(() -> Rule.FEATURE_CYCLE.checkAt(root))
                .hasMessageContaining("spot.detail")
                .hasMessageContaining("spot.map")
                .hasMessageContaining("spot.place");
    }

    @Test
    @DisplayName("domain 이 presentation·application·infrastructure 에 의존하면 계층 방향 위반이다")
    void layerDependenciesRuleRejectsDomainDependingOutward() {
        assertOnlyRuleFailsInLayeredLayout(
                Rule.LAYER_DEPENDENCIES,
                "violation.layer.outward",
                "spot.place.domain.Spot.<init>",
                "spot.place.application.SpotService",
                "spot.place.domain.SpotNaming",
                "spot.place.presentation.SpotController",
                "spot.place.domain.SpotAddress",
                "spot.place.infrastructure.SpotRow");
    }

    @Test
    @DisplayName("presentation 이 infrastructure 의 클래스나 domain 의 Spring Data 저장소를 쓰면 계층 방향 위반이다")
    void layerDependenciesRuleRejectsPresentationUsingPersistence() {
        assertOnlyRuleFailsInLayeredLayout(
                Rule.LAYER_DEPENDENCIES,
                "violation.layer.persistence",
                "spot.place.presentation.SpotController",
                "spot.place.infrastructure.SpotJpaRepository",
                "spot.place.presentation.SpotResponse",
                "spot.place.infrastructure.SpotRow",
                "spot.place.presentation.SpotQueryController",
                "spot.place.domain.SpotRepository",
                "spot.place.presentation.SpotPhotoController",
                "spot.place.domain.SpotPhotoStore");
    }

    @Test
    @DisplayName("presentation 이 common.storage·common.mail 을 쓰면 계층 방향 위반이다")
    void layerDependenciesRuleRejectsPresentationUsingStorageAndMail() {
        assertOnlyRuleFailsInLayeredLayout(
                Rule.LAYER_DEPENDENCIES,
                "violation.layer.adapter",
                "spot.place.presentation.SpotController",
                "common.storage.ImageStorage",
                "spot.place.presentation.SpotNoticeResponse",
                "common.mail.MailSender");
    }

    @Test
    @DisplayName("domain·infrastructure·presentation·common 의 클래스와 메서드에 단 @Transactional 과, 그것을 메타 애너테이션으로 단 것은 위반이다")
    void transactionalPlacementRuleRejectsTransactionalOutsideApplication() {
        assertOnlyRuleFailsInLayeredLayout(
                Rule.TRANSACTIONAL_PLACEMENT,
                "violation.transactional.misplaced",
                "spot.place.domain.Spot.rename",
                "spot.place.infrastructure.SpotClient.call",
                "spot.place.domain.SpotNaming",
                "spot.place.presentation.SpotController.show",
                "spot.place.domain.SpotTransaction",
                "spot.place.domain.SpotEditor",
                "common.storage.MediaUploadService.upload");
    }

    @Test
    @DisplayName(
            "@Scheduled·@Schedules 메서드나 ScheduledTaskRegistrar 에 작업을 등록하는 클래스가 run·runCountingFailures 를 부르지 않으면 위반이다")
    void scheduledJobRuleRejectsSchedulerBypassingRunner() {
        assertOnlyRuleFailsInLayeredLayout(
                Rule.SCHEDULED_JOB_RUNNER,
                "violation.scheduling.bypass",
                "spot.place.application.SpotCleanupScheduler.cleanUp",
                "spot.place.application.SpotRegisterOnlyScheduler.cleanUp",
                "spot.place.application.SpotMultiScheduleScheduler.cleanUp",
                "spot.place.domain.SpotTaskRegistrar",
                "spot.place.domain.SpotRegisterOnlyRegistrar");
    }

    @Test
    @DisplayName(
            "application 계층이 CrudRepository·PagingAndSortingRepository·JpaRepository 를 상속한 저장소를 쓰면 위반이고, 필요한 메서드만 선언한 domain 저장소는 쓸 수 있다")
    void applicationJpaRepositoryRuleRejectsJpaRepositoryDependency() {
        assertOnlyRuleFailsInLayeredLayout(
                Rule.APPLICATION_JPA_REPOSITORY,
                "violation.repository.open",
                "spot.place.application.SpotService",
                "spot.place.infrastructure.SpotJpaRepository",
                "spot.place.application.SpotFinder",
                "spot.place.infrastructure.SpotStore",
                "spot.place.application.SpotPager",
                "spot.place.infrastructure.SpotPageStore");
        assertThatThrownBy(() ->
                        Rule.APPLICATION_JPA_REPOSITORY.checkAt(LAYERED_FIXTURE_PACKAGE + ".violation.repository.open"))
                .hasMessageNotContaining("SpotReader");
    }

    @Test
    @DisplayName("now()·Clock.system*·System.currentTimeMillis()를 부르면 위반이다")
    void noImplicitSystemClockRuleRejectsDirectSystemClockRead() {
        assertOnlyRuleFailsInLayeredLayout(
                Rule.NO_IMPLICIT_SYSTEM_CLOCK,
                "violation.clock.now",
                "spot.place.application.SpotService",
                "spot.place.domain.SpotClockFactory",
                "spot.place.domain.SpotStopwatch");
    }

    @Test
    @DisplayName(
            "public 매퍼·Spring Data 저장소의 반환·타입 인자·매개변수·상속한 포트 메서드·타입 변수 경계·throws 에 public 이 아닌 타입이 있으면 프록시 시그니처 규칙 위반이다")
    void proxiedInterfaceRuleRejectsNonPublicTypesInPublicProxiedInterfaces() {
        String root = LAYERED_FIXTURE_PACKAGE + ".violation.proxy.signature";
        assertOnlyRuleFailsInLayeredLayout(
                Rule.PROXIED_INTERFACE_SIGNATURE,
                "violation.proxy.signature",
                "spot.place.infrastructure.SpotSearchMapper.selectCells(" + root
                        + ".spot.place.infrastructure.SpotAreaRow)",
                "spot.place.infrastructure.SpotCellRow",
                "spot.place.infrastructure.SpotSummaryRow$Badge",
                "spot.place.domain.SpotRepository.findNear(double, double) 이(가) public 이 아닌 타입을 쓴다: " + root
                        + ".spot.place.domain.Spot",
                "spot.place.infrastructure.SpotSearchMapper.selectLock(long) 이(가) public 이 아닌 타입을 쓴다: " + root
                        + ".spot.place.infrastructure.SpotLockRow",
                "spot.place.infrastructure.SpotSearchMapper.lockOrThrow(long) 이(가) public 이 아닌 타입을 쓴다: " + root
                        + ".spot.place.infrastructure.SpotLockRow$Locked",
                "spot.place.infrastructure.SpotLockPort.lockRow(long) 이(가) public 이 아닌 타입을 쓴다: " + root
                        + ".spot.place.infrastructure.SpotLockRow");
        assertThatThrownBy(() -> Rule.PROXIED_INTERFACE_SIGNATURE.checkAt(root))
                .hasMessageNotContaining("selectSummary")
                .hasMessageNotContaining("countAll")
                .hasMessageNotContaining("cellOf")
                .hasMessageNotContaining("lockId")
                .hasMessageNotContaining("maxOf");
    }

    @Test
    @DisplayName("계층 패키지 배치의 관리자 모듈에서도 /api/admin 응답의 email 필드를 찾고, 다른 규칙은 그 배치를 통과시킨다")
    void adminResponseRuleRejectsPersonalContactFieldsInLayeredModule() {
        assertOnlyRuleFailsInLayeredLayout(
                Rule.ADMIN_RESPONSE_PERSONAL_CONTACT,
                "violation.admin.leak",
                "admin.audit.presentation.AuditEntryResponse.email");
    }

    @ParameterizedTest
    @ValueSource(strings = {"email", "contactEmail", "phone_number", "memberCI", "ci", "PHONE", "emails"})
    @DisplayName("이름 토큰이 email·phone·contact·ci 이면 개인 연락 정보 필드로 본다")
    void personalContactNamesAreDetected(String fieldName) {
        assertThat(AdminResponseRules.isPersonalContactName(fieldName)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"city", "specificArea", "ciphertext", "social", "nickname", "id", "decimal"})
    @DisplayName("ci·phone 철자가 단어 안에만 들어 있으면 개인 연락 정보 필드로 보지 않는다")
    void wordsContainingTheLettersAreNotDetected(String fieldName) {
        assertThat(AdminResponseRules.isPersonalContactName(fieldName)).isFalse();
    }

    @Test
    @DisplayName("common 에 @Entity·@Mapper·Spring Data 저장소가 있으면 위반이다")
    void commonOwnsNoTablesRuleRejectsTableTypes() {
        assertOnlyRuleFailsInLayeredLayout(
                Rule.COMMON_NO_TABLES,
                "violation.table.common",
                "common.storage.StoredFile",
                "common.storage.StoredFileMapper",
                "common.storage.StoredFileRepository");
    }

    @Test
    @DisplayName("허용 의존 선언은 Modulith 모델에서 모듈 → 대상 모듈 표로 읽고, 선언이 없는 모듈·OPEN 모듈·선언끼리의 순환을 찾는다")
    void moduleDependenciesReadDeclarationsAndFindCycles() {
        ApplicationModules modules = ApplicationModules.of(MODULITH_FIXTURE_PACKAGE, location -> true);

        assertThat(ModuleDependencies.allowed(modules))
                .containsEntry("spot", Set.of("member", "common"))
                .containsEntry("weather", Set.of())
                .containsEntry("common", Set.of());
        assertThat(ModuleDependencies.undeclared(modules)).containsExactly("billing");
        assertThat(ModuleDependencies.open(modules)).containsExactly("common");
        assertThat(ModuleDependencies.cycle(Map.of("a", Set.of("b"), "b", Set.of("a"))))
                .hasValueSatisfying(cycle -> assertThat(cycle).contains("a").contains("b"));
    }

    @Test
    @DisplayName(
            "package-info 에 단 @NamedInterface, 이름이 api 가 아닌 것, propagate 를 끄지 않은 것을 찾고 api·propagate = false 는 통과시킨다")
    void looseNamedInterfacesAreFound() {
        String root = "archfixture.namedinterface";
        assertThat(ArchitectureRules.looseNamedInterfaces(new ClassFileImporter().importPackages(root)))
                .containsExactly(root + ".SpotInternal", root + ".SpotPropagating", root + ".package-info");
    }

    @Test
    @DisplayName("조건부 빈과 이름을 직접 준 빈, 매퍼까지 같은 빈 이름이면 겹친다고 본다")
    void duplicateBeanNamesAreFound() {
        String root = "archfixture.beanname";
        assertThat(ArchitectureRules.duplicateBeanNames(new ClassFileImporter().importPackages(root)))
                .containsExactly(
                        Map.entry("spotLookup", List.of(root + ".first.SpotLookup", root + ".second.SpotLookup")),
                        Map.entry(
                                "spotReader",
                                List.of(
                                        root + ".first.SpotReader",
                                        root + ".second.SpotReader",
                                        root + ".second.SpotWriter")));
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
