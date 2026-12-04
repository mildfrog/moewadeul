package com.moewadeul.common.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ArchitectureTest {

    private static final String ROOT_PACKAGE = "com.moewadeul";

    private static final ImportOption PRODUCTION = new ImportOption.DoNotIncludeTests();

    private static JavaClasses productionClasses;

    @BeforeAll
    static void importProductionClasses() {
        productionClasses = new ClassFileImporter().withImportOption(PRODUCTION).importPackages(ROOT_PACKAGE);
    }

    @Test
    @DisplayName("모듈(common 제외)의 클래스는 <모듈>.<기능>.<계층> 패키지에 두고, 계층은 presentation·application·domain·infrastructure 중 하나다")
    void classesSitInLayerPackages() {
        ArchitectureRules.layerPackagesRule(ROOT_PACKAGE).check(productionClasses);
    }

    @Test
    @DisplayName(
            "모듈(common 제외)에서 @Controller·@ControllerAdvice 는 presentation, @Service 는 application, @Entity·@Embeddable·@MappedSuperclass 와 필요한 메서드만 선언한 Repository 는 domain, @Mapper 와 CrudRepository·PagingAndSortingRepository·JpaRepository 를 상속한 저장소와 @Repository 는 infrastructure 에 둔다")
    void classesSitInLayerOfTheirRole() {
        ArchitectureRules.layerRolesRule(ROOT_PACKAGE).check(productionClasses);
    }

    @Test
    @DisplayName("모듈은 package-info 에 선언한 모듈에만, 그 모듈이 api 이름의 @NamedInterface 로 연 타입으로만 의존하고 순환하지 않는다")
    void modulesFollowDeclaredBoundaries() {
        ModuleDependencies.application().verify();
    }

    @Test
    @DisplayName(
            "@NamedInterface 는 타입에만 이름 api 와 propagate = false 로 단다(package-info 에 달면 패키지 전체가, 기본값 true 는 시그니처에 나온 타입까지 열린다)")
    void namedInterfacesOpenOnlyAnnotatedTypes() {
        assertThat(ArchitectureRules.looseNamedInterfaces(productionClasses))
                .as("package-info 에 달렸거나, api 가 아니거나, propagate = true 인 @NamedInterface")
                .isEmpty();
    }

    @Test
    @DisplayName("모든 모듈은 package-info 에 허용 의존을 닫힌 목록으로 선언하고, common 만 OPEN 이며, 선언끼리 순환하지 않는다")
    void everyModuleDeclaresAcyclicAllowedDependencies() {
        assertThat(ModuleDependencies.undeclared(ModuleDependencies.application()))
                .as("allowedDependencies 를 선언하지 않은 모듈")
                .isEmpty();
        assertThat(ModuleDependencies.open(ModuleDependencies.application()))
                .as("내부 타입까지 여는 OPEN 모듈")
                .containsExactly("common");
        assertThat(ModuleDependencies.cycle(ModuleDependencies.allowed()))
                .as("허용 의존 선언의 순환")
                .isEmpty();
    }

    @Test
    @DisplayName(ArchitectureRules.FEATURE_CYCLES)
    void featuresDoNotDependOnEachOtherInCycles() {
        ArchitectureRules.featureCycleRule(ROOT_PACKAGE).check(productionClasses);
    }

    @Test
    @DisplayName(ArchitectureRules.LAYER_DEPENDENCIES)
    void layersDependOnlyInDirection() {
        ArchitectureRules.layerDependenciesRule(ROOT_PACKAGE).check(productionClasses);
    }

    @Test
    @DisplayName("application 계층은 CrudRepository·PagingAndSortingRepository·JpaRepository 를 상속한 저장소를 쓰지 않는다")
    void applicationDoesNotUseRepositoriesOpeningAllMethods() {
        ArchitectureRules.applicationJpaRepositoryRule(ROOT_PACKAGE).check(productionClasses);
    }

    @Test
    @DisplayName("@Transactional 은 application 계층에만 둔다")
    void transactionalIsOnlyInApplication() {
        ArchitectureRules.transactionalPlacementRule(ROOT_PACKAGE).check(productionClasses);
    }

    @Test
    @DisplayName("JDK 프록시가 구현하는 public 매퍼·저장소의 메서드 시그니처에는 public 타입만 쓴다")
    void proxiedInterfacesExposeOnlyPublicTypes() {
        ArchitectureRules.proxiedInterfaceSignatureRule(ROOT_PACKAGE).check(productionClasses);
    }

    @Test
    @DisplayName("@Scheduled 메서드와 ScheduledTaskRegistrar 로 등록한 작업은 ScheduledJobRunner 를 거쳐 실패 수를 센다")
    void scheduledWorkRunsThroughJobRunner() {
        ArchitectureRules.scheduledJobsRunThroughRunnerRule(ROOT_PACKAGE).check(productionClasses);
    }

    @Test
    @DisplayName("운영 코드는 ClockConfig 밖에서 시스템 시계를 직접 읽지 않는다")
    void productionCodeDoesNotReadSystemClock() {
        ArchitectureRules.noImplicitSystemClockRule(ROOT_PACKAGE).check(productionClasses);
    }

    @Test
    @DisplayName("common 은 DB 표를 갖지 않는다")
    void commonOwnsNoTables() {
        ArchitectureRules.commonOwnsNoTablesRule(ROOT_PACKAGE).check(productionClasses);
    }

    @Test
    @DisplayName("관리자 API 응답에는 회원의 이메일·연락 수단·연계정보 필드가 없다")
    void adminResponsesHaveNoPersonalContactFields() {
        ArchitectureRules.adminResponsesHidePersonalContactRule(
                        ROOT_PACKAGE, ArchitectureRules.ADMIN_RESPONSE_EXEMPTIONS)
                .check(productionClasses);
    }

    @Test
    @DisplayName("스캔되는 빈은 조건과 상관없이 빈 이름이 겹치지 않는다")
    void scannedBeanNamesAreUnique() {
        assertThat(ArchitectureRules.duplicateBeanNames(productionClasses))
                .as("이름이 겹치는 빈")
                .isEmpty();
    }
}
