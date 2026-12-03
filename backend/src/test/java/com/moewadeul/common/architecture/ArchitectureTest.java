package com.moewadeul.common.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static org.assertj.core.api.Assertions.assertThat;

import com.moewadeul.common.transaction.RowLockWritePermits;
import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaAnnotation;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.core.importer.Location;
import java.beans.Introspector;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.modulith.NamedInterface;

class ArchitectureTest {

    private static final String ROOT_PACKAGE = "com.moewadeul";

    private static final ImportOption PRODUCTION = new ImportOption.DoNotIncludeTests();

    private static JavaClasses productionClasses;

    @BeforeAll
    static void importProductionClasses() {
        productionClasses = new ClassFileImporter().withImportOption(PRODUCTION).importPackages(ROOT_PACKAGE);
    }

    @Test
    @DisplayName("[ADR-005] 모듈의 클래스는 <모듈>.<기능>.<계층> 패키지에 두고, 계층은 클래스의 역할과 같다")
    void classesSitInLayerPackagesMatchingTheirRole() {
        ArchitectureRules.layerPlacementRule(ROOT_PACKAGE).check(productionClasses);
    }

    @Test
    @DisplayName("[ADR-005] 모듈은 package-info 에 선언한 모듈에만, 그 모듈이 api 이름의 @NamedInterface 로 연 타입으로만 의존하고 순환하지 않는다")
    void modulesFollowDeclaredBoundaries() {
        ModuleDependencies.application().verify();
    }

    @Test
    @DisplayName(
            "[ADR-005] @NamedInterface 는 타입에만 이름 api 와 propagate = false 로 단다(package-info 에 달면 패키지 전체가, 기본값 true 는 시그니처에 나온 타입까지 열린다)")
    void namedInterfacesOpenOnlyAnnotatedTypes() {
        List<String> loose = productionClasses.stream()
                .filter(javaClass -> javaClass.isAnnotatedWith(NamedInterface.class))
                .filter(javaClass -> {
                    NamedInterface named = javaClass.getAnnotationOfType(NamedInterface.class);
                    List<String> names = Stream.concat(Arrays.stream(named.value()), Arrays.stream(named.name()))
                            .toList();
                    return javaClass.getSimpleName().equals("package-info")
                            || named.propagate()
                            || !names.equals(List.of("api"));
                })
                .map(JavaClass::getName)
                .sorted()
                .toList();

        assertThat(loose)
                .as("package-info 에 달렸거나, api 가 아니거나, propagate = true 인 @NamedInterface")
                .isEmpty();
    }

    @Test
    @DisplayName("[ADR-005] 모든 모듈은 package-info 에 허용 의존을 닫힌 목록으로 선언하고, common 만 OPEN 이며, 선언끼리 순환하지 않는다")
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
    @DisplayName("[ADR-005] 같은 모듈 안의 기능 패키지는 서로 순환해서 의존하지 않는다")
    void featuresDoNotDependOnEachOtherInCycles() {
        ArchitectureRules.featureCycleRule(ROOT_PACKAGE).check(productionClasses);
    }

    @Test
    @DisplayName("[ADR-005] domain 계층은 presentation·application·infrastructure 계층에 의존하지 않는다")
    void domainDoesNotDependOnApiOrInfra() {
        ArchitectureRules.domainIndependenceRule(ROOT_PACKAGE).check(productionClasses);
    }

    @Test
    @DisplayName("[ADR-005] presentation 계층은 영속 계층을 직접 쓰지 않는다")
    void apiDoesNotUsePersistenceDirectly() {
        ArchitectureRules.apiPersistenceRule(ROOT_PACKAGE).check(productionClasses);
    }

    @Test
    @DisplayName("[ADR-009] application 계층은 domain 저장소를 쓰고 *JpaRepository를 직접 쓰지 않는다")
    void applicationDoesNotUseJpaRepositoryDirectly() {
        ArchitectureRules.applicationJpaRepositoryRule(ROOT_PACKAGE).check(productionClasses);
    }

    @Test
    @DisplayName("[ADR-009] domain 계층에는 저장소가 아닌 외부 포트를 두지 않는다")
    void domainHoldsOnlyRepositoryPorts() {
        ArchitectureRules.domainPortRule(ROOT_PACKAGE).check(productionClasses);
    }

    @Test
    @DisplayName("[ADR-005] presentation 계층은 common.storage·common.mail 을 직접 쓰지 않는다")
    void apiDoesNotUseExternalAdaptersDirectly() {
        ArchitectureRules.apiExternalAdapterRule(ROOT_PACKAGE).check(productionClasses);
    }

    @Test
    @DisplayName("[ADR-005] @Transactional 은 application 계층에만 둔다")
    void transactionalIsOnlyInApplication() {
        ArchitectureRules.transactionalPlacementRule(ROOT_PACKAGE).check(productionClasses);
    }

    @Test
    @DisplayName("[ADR-005] JDK 프록시가 구현하는 public 매퍼·저장소의 메서드 시그니처에는 public 타입만 쓴다")
    void proxiedInterfacesExposeOnlyPublicTypes() {
        ArchitectureRules.proxiedInterfaceSignatureRule(ROOT_PACKAGE).check(productionClasses);
    }

    @Test
    @DisplayName("[ADR-012] @Scheduled 메서드는 모두 ScheduledJobRunner를 거친다")
    void scheduledMethodsRunThroughJobRunner() {
        ArchitectureRules.scheduledJobsRunThroughRunnerRule(ROOT_PACKAGE).check(productionClasses);
    }

    @Test
    @DisplayName("[ADR-012] ScheduledTaskRegistrar 로 작업을 등록하는 클래스는 ScheduledJobRunner를 거친다")
    void registrarTasksRunThroughJobRunner() {
        ArchitectureRules.scheduledTaskRegistrarUsesRunnerRule(ROOT_PACKAGE).check(productionClasses);
    }

    @Test
    @DisplayName("[ADR-005] 운영 코드는 ClockConfig 밖에서 시스템 시계를 직접 읽지 않는다")
    void productionCodeDoesNotReadSystemClock() {
        ArchitectureRules.noImplicitSystemClockRule(ROOT_PACKAGE).check(productionClasses);
    }

    @Test
    @DisplayName("[ADR-005] common 의 하위 패키지는 기술 패키지 표나 공유 커널 표에 올라 있다")
    void commonPackagesAreClassified() {
        ArchitectureRules.commonPackageClassificationRule(ROOT_PACKAGE).check(productionClasses);
    }

    @Test
    @DisplayName("[ADR-005] common 은 DB 표를 갖지 않는다")
    void commonOwnsNoTables() {
        ArchitectureRules.commonOwnsNoTablesRule(ROOT_PACKAGE).check(productionClasses);
    }

    @Test
    @DisplayName("[ADR-005] common 의 공유 커널 클래스는 둘 이상의 모듈이 쓴다")
    void sharedKernelIsShared() {
        ArchitectureRules.sharedKernelIsSharedRule(ROOT_PACKAGE).check(productionClasses);
    }

    @Test
    @DisplayName("[ADR-005] common 의 공유 커널에는 스프링 빈이 없다")
    void sharedKernelHoldsOnlyValues() {
        ArchitectureRules.sharedKernelHoldsOnlyValuesRule(ROOT_PACKAGE).check(productionClasses);
    }

    @Test
    @DisplayName("[ADR-012] common 에는 @Scheduled 나 ScheduledTaskRegistrar 등록이 없다")
    void commonHasNoSchedulers() {
        ArchitectureRules.commonHasNoSchedulerRule(ROOT_PACKAGE).check(productionClasses);
    }

    @Test
    @DisplayName("[ADR-005] 운영 코드의 public 최상위 클래스는 자기 패키지 밖의 운영·테스트 코드에서 쓰인다")
    void publicClassesAreUsedOutsideTheirPackage() {
        DescribedPredicate<JavaClass> production = DescribedPredicate.describe(
                "are production classes",
                javaClass -> javaClass
                        .getSource()
                        .map(source -> PRODUCTION.includes(Location.of(source.getUri())))
                        .orElse(true));
        ArchitectureRules.publicClassesAreUsedOutsideTheirPackageRule(ROOT_PACKAGE, production)
                .check(new ClassFileImporter().importPackages(ROOT_PACKAGE));
    }

    @Test
    @DisplayName("[ADR-005] outbox 이벤트는 표에 적힌 모듈이 기록하고 적힌 모듈이 처리한다")
    void outboxEventFlowsMatchTable() {
        ArchitectureRules.eventFlowRule(ROOT_PACKAGE).check(productionClasses);
    }

    @Test
    @DisplayName("[NFR-11] 관리자 API 응답에는 회원의 이메일·연락 수단·연계정보 필드가 없다")
    void adminResponsesHaveNoPersonalContactFields() {
        ArchitectureRules.adminResponsesHidePersonalContactRule(
                        ROOT_PACKAGE, ArchitectureRules.ADMIN_RESPONSE_EXEMPTIONS)
                .check(productionClasses);
    }

    @Test
    @DisplayName("행사 신청과 베이스캠프 합류는 자체 잠금 설계가 있어 신고용 쓰기 허가를 거치지 않는다")
    void programAndBasecampDoNotUseRowLockWritePermits() {
        noClasses()
                .that()
                .resideInAnyPackage(ROOT_PACKAGE + ".program..", ROOT_PACKAGE + ".basecamp..")
                .should()
                .dependOnClassesThat()
                .areAssignableTo(RowLockWritePermits.class)
                .check(productionClasses);
    }

    // 조건부 빈은 테스트 프로필에서 꺼져 있어 컨텍스트가 이름 충돌을 보지 못한다. 그래서 조건과 상관없이 이름만 비교한다.
    @Test
    @DisplayName("스캔되는 빈은 조건과 상관없이 빈 이름이 겹치지 않는다")
    void scannedBeanNamesAreUnique() {
        Map<String, List<String>> classesByBeanName = productionClasses.stream()
                .filter(ArchitectureTest::isScannedBean)
                .collect(Collectors.groupingBy(
                        ArchitectureTest::beanName, Collectors.mapping(JavaClass::getName, Collectors.toList())));

        assertThat(classesByBeanName)
                .allSatisfy((name, classes) ->
                        assertThat(classes).as("빈 이름 %s", name).hasSize(1));
    }

    private static boolean isScannedBean(JavaClass javaClass) {
        if (javaClass.isInterface()) {
            return javaClass.isAnnotatedWith("org.apache.ibatis.annotations.Mapper")
                    || javaClass.isAssignableTo("org.springframework.data.repository.Repository");
        }
        return !javaClass.isAnnotation() && javaClass.isMetaAnnotatedWith("org.springframework.stereotype.Component");
    }

    private static String beanName(JavaClass javaClass) {
        return javaClass.getAnnotations().stream()
                .filter(annotation ->
                        annotation.getRawType().isMetaAnnotatedWith("org.springframework.stereotype.Component")
                                || annotation.getRawType().getName().equals("org.springframework.stereotype.Component"))
                .map(ArchitectureTest::explicitName)
                .filter(name -> !name.isEmpty())
                .findFirst()
                .orElseGet(() -> Introspector.decapitalize(javaClass.getSimpleName()));
    }

    private static String explicitName(JavaAnnotation<?> annotation) {
        return annotation
                .get("value")
                .filter(String.class::isInstance)
                .map(String.class::cast)
                .orElse("");
    }
}
