package com.moewadeul.common.architecture;

import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideOutsideOfPackage;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.codeUnits;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaGenericArrayType;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.domain.JavaMethodCall;
import com.tngtech.archunit.core.domain.JavaModifier;
import com.tngtech.archunit.core.domain.JavaParameterizedType;
import com.tngtech.archunit.core.domain.JavaType;
import com.tngtech.archunit.core.domain.JavaTypeVariable;
import com.tngtech.archunit.core.domain.JavaWildcardType;
import com.tngtech.archunit.core.domain.properties.CanBeAnnotated;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.CompositeArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import com.tngtech.archunit.lang.syntax.elements.GivenClassesConjunction;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class ArchitectureRules {

    static final String COMMON = "common";

    /**
     * 관리자 응답에서 필드를 알 수 없는 타입을 받아 주는 자리다. 키는 그 타입을 들고 있는 필드의 전체 이름이고 값은 받아 주는 이유다.
     * 어떤 위반에도 맞지 않는 키가 남으면 규칙이 실패한다.
     */
    static final Map<String, String> ADMIN_RESPONSE_EXEMPTIONS = Map.of(
            "com.moewadeul.admin.audit.presentation.AuditLogResponse.detail",
            "감사 기록 상세는 관리자 행위의 대상 정보를 담는 자유 형식 JSON이라 필드 이름으로 볼 수 없다");

    private static final String PACKAGE_INFO = "package-info";

    private static final String APPLICATION = "application";
    private static final String PRESENTATION = "presentation";
    private static final String DOMAIN = "domain";
    private static final String INFRASTRUCTURE = "infrastructure";
    private static final List<String> LAYER_NAMES = List.of(PRESENTATION, APPLICATION, DOMAIN, INFRASTRUCTURE);
    private static final List<String> EXTERNAL_ADAPTER_PACKAGES = List.of("storage", "mail");
    private static final String SCHEDULED = "org.springframework.scheduling.annotation.Scheduled";
    private static final String SCHEDULES = "org.springframework.scheduling.annotation.Schedules";
    private static final String SCHEDULED_JOB_RUNNER = "com.moewadeul.common.scheduling.ScheduledJobRunner";
    private static final Set<String> JOB_RUNNER_ENTRY_METHODS = Set.of("run", "runCountingFailures");
    private static final String SCHEDULED_TASK_REGISTRAR =
            "org.springframework.scheduling.config.ScheduledTaskRegistrar";

    private static final String CLOCK = "java.time.Clock";
    private static final Set<String> TIME_TYPES_WITH_NOW = Set.of(
            "java.time.Instant",
            "java.time.LocalDate",
            "java.time.LocalDateTime",
            "java.time.LocalTime",
            "java.time.OffsetDateTime",
            "java.time.OffsetTime",
            "java.time.ZonedDateTime",
            "java.time.Year",
            "java.time.YearMonth",
            "java.time.MonthDay");
    private static final String CLOCK_CONFIG = "common.time.ClockConfig";

    private static final String MYBATIS_MAPPER = "org.apache.ibatis.annotations.Mapper";
    private static final String ENTITY = "jakarta.persistence.Entity";
    private static final String SPRING_DATA_REPOSITORY = "org.springframework.data.repository.Repository";
    private static final List<String> SPRING_DATA_OPEN_REPOSITORIES = List.of(
            "org.springframework.data.repository.CrudRepository",
            "org.springframework.data.repository.PagingAndSortingRepository");
    private static final List<String> TRANSACTIONAL_TYPES =
            List.of("org.springframework.transaction.annotation.Transactional", "jakarta.transaction.Transactional");

    static final String LAYER_DEPENDENCIES =
            "presentation 은 어느 계층도 쓰지 않고, application 은 presentation·infrastructure 만, infrastructure 는 application 만 쓴다."
                    + " domain 의 Spring Data 저장소와 common.storage·common.mail 은 presentation 이 쓰지 않는다";
    static final String FEATURE_CYCLES = "기능 패키지(<모듈>.<기능>)는 모듈 안팎을 가리지 않고 서로 순환해서 의존하지 않는다";

    private ArchitectureRules() {}

    public static ArchRule layerPackagesRule(String rootPackage) {
        return classes()
                .that(inModules(rootPackage))
                .and()
                .doNotHaveSimpleName(PACKAGE_INFO)
                .should()
                .resideInAnyPackage(LAYER_NAMES.stream()
                        .map(layer -> layerPackage(rootPackage, layer))
                        .toArray(String[]::new))
                .as("모듈의 클래스는 <모듈>.<기능>.<계층> 패키지에 두고, 계층은 presentation·application·domain·infrastructure 중 하나다")
                .allowEmptyShould(true);
    }

    public static ArchRule layerRolesRule(String rootPackage) {
        return CompositeArchRule.of(inLayer(
                        rootPackage,
                        PRESENTATION,
                        annotatedWithAny(
                                "org.springframework.stereotype.Controller",
                                "org.springframework.web.bind.annotation.ControllerAdvice")))
                .and(inLayer(rootPackage, APPLICATION, annotatedWithAny("org.springframework.stereotype.Service")))
                .and(inLayer(
                        rootPackage,
                        DOMAIN,
                        annotatedWithAny(
                                ENTITY, "jakarta.persistence.Embeddable", "jakarta.persistence.MappedSuperclass")))
                .and(inLayer(
                        rootPackage,
                        DOMAIN,
                        DescribedPredicate.describe(
                                "are aggregate repositories", ArchitectureRules::isAggregateRepository)))
                .and(inLayer(
                        rootPackage,
                        INFRASTRUCTURE,
                        annotatedWithAny(MYBATIS_MAPPER, "org.springframework.stereotype.Repository")))
                .and(inLayer(
                        rootPackage,
                        INFRASTRUCTURE,
                        DescribedPredicate.describe("open all repository methods", ArchitectureRules::opensAllMethods)))
                .as(
                        "@Controller·@ControllerAdvice 는 presentation, @Service 는 application, @Entity·@Embeddable·@MappedSuperclass 와"
                                + " 필요한 메서드만 선언한 Repository 는 domain, @Mapper 와 CrudRepository·PagingAndSortingRepository·JpaRepository 를"
                                + " 상속한 저장소와 @Repository 는 infrastructure 에 둔다");
    }

    public static ArchRule layerDependenciesRule(String rootPackage) {
        DescribedPredicate<JavaClass> inDomain = resideInAPackage(layerPackage(rootPackage, DOMAIN) + "..");
        DescribedPredicate<JavaClass> repository = DescribedPredicate.and(
                inDomain,
                DescribedPredicate.describe("are Spring Data repositories", ArchitectureRules::isAggregateRepository));
        return layeredArchitecture()
                .consideringOnlyDependenciesInLayers()
                .layer("Presentation")
                .definedBy(layerPackage(rootPackage, PRESENTATION) + "..")
                .layer("Application")
                .definedBy(layerPackage(rootPackage, APPLICATION) + "..")
                .layer("Repository")
                .definedBy(repository)
                .layer("Domain")
                .definedBy(DescribedPredicate.and(inDomain, DescribedPredicate.not(repository)))
                .layer("Infrastructure")
                .definedBy(layerPackage(rootPackage, INFRASTRUCTURE) + "..")
                .layer("ExternalAdapter")
                .definedBy(EXTERNAL_ADAPTER_PACKAGES.stream()
                        .map(name -> rootPackage + "." + COMMON + "." + name + "..")
                        .toArray(String[]::new))
                .whereLayer("Presentation")
                .mayNotBeAccessedByAnyLayer()
                .whereLayer("Application")
                .mayOnlyBeAccessedByLayers("Presentation", "Infrastructure")
                .whereLayer("Repository")
                .mayOnlyBeAccessedByLayers("Application", "Domain", "Infrastructure")
                .whereLayer("Infrastructure")
                .mayOnlyBeAccessedByLayers("Application")
                .whereLayer("ExternalAdapter")
                .mayOnlyBeAccessedByLayers("Application", "Domain", "Infrastructure")
                .as(LAYER_DEPENDENCIES)
                .allowEmptyShould(true);
    }

    public static ArchRule featureCycleRule(String rootPackage) {
        return slices().matching(rootPackage + ".(*).(*)..")
                .namingSlices("$1.$2")
                .that(DescribedPredicate.describe(
                        "are module features", slice -> !slice.getDescription().startsWith(COMMON + ".")))
                .should()
                .beFreeOfCycles()
                .as(FEATURE_CYCLES)
                .allowEmptyShould(true);
    }

    public static ArchRule applicationJpaRepositoryRule(String rootPackage) {
        return noClasses()
                .that()
                .resideInAPackage(layerPackage(rootPackage, APPLICATION))
                .should()
                .dependOnClassesThat(
                        DescribedPredicate.describe("open all repository methods", ArchitectureRules::opensAllMethods))
                .as("application 계층은 CrudRepository·PagingAndSortingRepository·JpaRepository 를 상속한 저장소를 쓰지 않는다")
                .allowEmptyShould(true);
    }

    public static ArchRule transactionalPlacementRule(String rootPackage) {
        DescribedPredicate<CanBeAnnotated> transactional =
                DescribedPredicate.describe("are @Transactional", ArchitectureRules::isTransactional);
        String application = layerPackage(rootPackage, APPLICATION);
        String common = rootPackage + "." + COMMON + "..";
        return CompositeArchRule.of(classes()
                        .that()
                        .resideInAPackage(rootPackage + "..")
                        .and(transactional)
                        .should()
                        .resideInAPackage(application)
                        .andShould()
                        .resideOutsideOfPackage(common))
                .and(codeUnits()
                        .that()
                        .areDeclaredInClassesThat()
                        .resideInAPackage(rootPackage + "..")
                        .and(transactional)
                        .should()
                        .beDeclaredInClassesThat()
                        .resideInAPackage(application)
                        .andShould()
                        .beDeclaredInClassesThat()
                        .resideOutsideOfPackage(common))
                .as("@Transactional 은 application 계층에만 둔다")
                .allowEmptyShould(true);
    }

    public static ArchRule proxiedInterfaceSignatureRule(String rootPackage) {
        return inRoot(rootPackage)
                .and(DescribedPredicate.describe(
                        "are public interfaces that MyBatis or Spring Data implements with a JDK proxy",
                        ArchitectureRules::isPublicProxiedInterface))
                .should(exposeOnlyPublicTypes(rootPackage))
                .as("JDK 프록시가 구현하는 public 매퍼·저장소의 메서드 시그니처에는 public 타입만 쓴다")
                .allowEmptyShould(true);
    }

    public static ArchRule scheduledJobsRunThroughRunnerRule(String rootPackage) {
        return inRoot(rootPackage)
                .should(scheduledWorkUsesJobRunner())
                .as("@Scheduled 메서드와 ScheduledTaskRegistrar 로 등록한 작업은 ScheduledJobRunner 를 거쳐 실패 수를 센다")
                .allowEmptyShould(true);
    }

    public static ArchRule commonOwnsNoTablesRule(String rootPackage) {
        return noClasses()
                .that()
                .resideInAPackage(rootPackage + "." + COMMON + "..")
                .should()
                .beAnnotatedWith(ENTITY)
                .orShould()
                .beAnnotatedWith(MYBATIS_MAPPER)
                .orShould()
                .beAssignableTo(SPRING_DATA_REPOSITORY)
                .as("common 은 DB 표를 갖지 않는다")
                .allowEmptyShould(true);
    }

    public static ArchRule noImplicitSystemClockRule(String rootPackage) {
        return inRoot(rootPackage)
                .and(DescribedPredicate.describe(
                        "are not ClockConfig",
                        javaClass -> !javaClass.getName().equals(rootPackage + "." + CLOCK_CONFIG)))
                .should(notReadSystemClock())
                .as("운영 코드는 ClockConfig 밖에서 시스템 시계를 직접 읽지 않는다")
                .allowEmptyShould(true);
    }

    public static ArchRule adminResponsesHidePersonalContactRule(String rootPackage) {
        return adminResponsesHidePersonalContactRule(rootPackage, Map.of());
    }

    public static ArchRule adminResponsesHidePersonalContactRule(String rootPackage, Map<String, String> exemptions) {
        return inRoot(rootPackage)
                .should(AdminResponseRules.exposeNoPersonalContact(
                        javaClass -> javaClass.getPackageName().startsWith(rootPackage + "."), exemptions))
                .as("관리자 API 응답에는 회원의 이메일·연락 수단·연계정보 필드가 없다")
                .allowEmptyShould(true);
    }

    private static ArchCondition<JavaClass> scheduledWorkUsesJobRunner() {
        return new ArchCondition<>("call ScheduledJobRunner from every scheduled job") {
            @Override
            public void check(JavaClass item, ConditionEvents events) {
                for (JavaMethod method : item.getMethods()) {
                    boolean scheduled = method.isAnnotatedWith(SCHEDULED) || method.isAnnotatedWith(SCHEDULES);
                    if (scheduled && !callsJobRunner(method.getMethodCallsFromSelf())) {
                        events.add(SimpleConditionEvent.violated(
                                method,
                                "@Scheduled 메서드가 ScheduledJobRunner 를 거치지 않아 실패가 moewadeul.scheduled.job.failures 에 잡히지 않는다: "
                                        + method.getFullName()));
                    }
                }
                boolean registers = item.getMethodCallsFromSelf().stream()
                        .anyMatch(call -> call.getTargetOwner().getName().equals(SCHEDULED_TASK_REGISTRAR)
                                && call.getName().startsWith("add")
                                && call.getName().endsWith("Task"));
                if (registers && !callsJobRunner(item.getMethodCallsFromSelf())) {
                    events.add(SimpleConditionEvent.violated(
                            item,
                            "ScheduledTaskRegistrar 로 등록한 작업이 ScheduledJobRunner 를 거치지 않아 실패가 moewadeul.scheduled.job.failures 에 잡히지 않는다: "
                                    + item.getName()));
                }
            }

            private boolean callsJobRunner(Set<JavaMethodCall> calls) {
                return calls.stream()
                        .anyMatch(call -> call.getTargetOwner().getName().equals(SCHEDULED_JOB_RUNNER)
                                && JOB_RUNNER_ENTRY_METHODS.contains(call.getName()));
            }
        };
    }

    private static ArchCondition<JavaClass> notReadSystemClock() {
        return new ArchCondition<>("not read the system clock directly") {
            @Override
            public void check(JavaClass item, ConditionEvents events) {
                for (JavaMethodCall call : item.getMethodCallsFromSelf()) {
                    String owner = call.getTargetOwner().getName();
                    boolean implicitNow = call.getName().equals("now")
                            && TIME_TYPES_WITH_NOW.contains(owner)
                            && !call.getTarget().getRawParameterTypes().stream()
                                    .anyMatch(type -> type.getName().equals(CLOCK));
                    boolean systemClock = owner.equals(CLOCK) && call.getName().startsWith("system");
                    if (implicitNow || systemClock) {
                        events.add(SimpleConditionEvent.violated(
                                call,
                                "주입받은 Clock 을 쓰지 않고 시스템 시계를 직접 읽는다(MutableClock 으로 옮길 수 없다): "
                                        + call.getDescription()));
                    }
                }
            }
        };
    }

    /**
     * public 인터페이스만 구현하는 JDK 프록시는 대상 패키지가 아닌 동적 모듈에 생긴다. 그 프록시는 시그니처의 package-private 타입에
     * 접근하지 못해 호출 때 IllegalAccessError 를 낸다. 컴파일과 단위 테스트는 통과하므로 여기서 미리 막는다(#1144).
     */
    private static ArchCondition<JavaClass> exposeOnlyPublicTypes(String rootPackage) {
        return new ArchCondition<>("declare only public types in method signatures") {
            @Override
            public void check(JavaClass item, ConditionEvents events) {
                for (JavaMethod method : proxiedMethods(item, rootPackage)) {
                    signatureTypes(method).stream()
                            .filter(type -> !isAccessibleEverywhere(type))
                            .forEach(type -> events.add(SimpleConditionEvent.violated(
                                    item,
                                    "public 프록시 인터페이스 " + item.getName() + " 의 " + method.getFullName()
                                            + " 이(가) public 이 아닌 타입을 쓴다: " + type.getName())));
                }
            }
        };
    }

    private static boolean isPublicProxiedInterface(JavaClass javaClass) {
        return javaClass.isInterface()
                && isAccessibleEverywhere(javaClass)
                && (hasAnyAnnotation(javaClass, List.of(MYBATIS_MAPPER))
                        || javaClass.isAssignableTo(SPRING_DATA_REPOSITORY));
    }

    private static Set<JavaMethod> proxiedMethods(JavaClass proxied, String rootPackage) {
        Set<JavaMethod> methods = new LinkedHashSet<>(proxied.getMethods());
        proxied.getAllRawInterfaces().stream()
                .filter(type -> type.getPackageName().startsWith(rootPackage + "."))
                .forEach(type -> methods.addAll(type.getMethods()));
        methods.removeIf(method -> method.getModifiers().contains(JavaModifier.STATIC)
                || method.getModifiers().contains(JavaModifier.PRIVATE));
        return methods;
    }

    private static Set<JavaClass> signatureTypes(JavaMethod method) {
        List<JavaType> signature = new ArrayList<>(method.getParameterTypes());
        signature.add(method.getReturnType());
        signature.addAll(method.getThrowsClause().getTypes());
        Set<JavaClass> types = new LinkedHashSet<>();
        Set<JavaType> visited = new HashSet<>();
        signature.forEach(type -> collectSignatureTypes(type, types, visited));
        return types;
    }

    private static void collectSignatureTypes(JavaType type, Set<JavaClass> types, Set<JavaType> visited) {
        if (!visited.add(type)) {
            return;
        }
        switch (type) {
            case JavaParameterizedType parameterized -> {
                collectSignatureTypes(parameterized.toErasure(), types, visited);
                parameterized
                        .getActualTypeArguments()
                        .forEach(argument -> collectSignatureTypes(argument, types, visited));
            }
            case JavaWildcardType wildcard -> {
                wildcard.getUpperBounds().forEach(bound -> collectSignatureTypes(bound, types, visited));
                wildcard.getLowerBounds().forEach(bound -> collectSignatureTypes(bound, types, visited));
            }
            case JavaTypeVariable<?> variable ->
                variable.getUpperBounds().forEach(bound -> collectSignatureTypes(bound, types, visited));
            case JavaGenericArrayType array -> collectSignatureTypes(array.getComponentType(), types, visited);
            case JavaClass javaClass -> {
                JavaClass base = javaClass.isArray() ? javaClass.getBaseComponentType() : javaClass;
                if (!base.isPrimitive()) {
                    types.add(base);
                }
            }
            default -> {}
        }
    }

    private static boolean isAccessibleEverywhere(JavaClass javaClass) {
        for (JavaClass type = javaClass; ; type = type.getEnclosingClass().get()) {
            if (!type.getModifiers().contains(JavaModifier.PUBLIC)) {
                return false;
            }
            if (type.getEnclosingClass().isEmpty()) {
                return true;
            }
        }
    }

    private static boolean opensAllMethods(JavaClass type) {
        return type.isInterface() && SPRING_DATA_OPEN_REPOSITORIES.stream().anyMatch(type::isAssignableTo);
    }

    private static boolean isTransactional(CanBeAnnotated element) {
        return TRANSACTIONAL_TYPES.stream()
                .anyMatch(type -> element.isAnnotatedWith(type) || element.isMetaAnnotatedWith(type));
    }

    private static GivenClassesConjunction inRoot(String rootPackage) {
        return classes().that().resideInAPackage(rootPackage + "..");
    }

    private static String layerPackage(String rootPackage, String layer) {
        return rootPackage + ".*.*." + layer;
    }

    private static DescribedPredicate<JavaClass> inModules(String rootPackage) {
        return resideInAPackage(rootPackage + ".*..").and(resideOutsideOfPackage(rootPackage + "." + COMMON + ".."));
    }

    private static ArchRule inLayer(String rootPackage, String layer, DescribedPredicate<JavaClass> role) {
        return classes()
                .that(inModules(rootPackage))
                .and(role)
                .should()
                .resideInAPackage(layerPackage(rootPackage, layer))
                .allowEmptyShould(true);
    }

    private static DescribedPredicate<JavaClass> annotatedWithAny(String... annotations) {
        return DescribedPredicate.describe(
                "are annotated with " + String.join(", ", annotations),
                javaClass -> hasAnyAnnotation(javaClass, List.of(annotations)));
    }

    private static boolean isAggregateRepository(JavaClass type) {
        return type.isInterface() && type.isAssignableTo(SPRING_DATA_REPOSITORY) && !opensAllMethods(type);
    }

    private static boolean hasAnyAnnotation(JavaClass type, List<String> annotations) {
        return annotations.stream()
                .anyMatch(annotation -> type.isAnnotatedWith(annotation) || type.isMetaAnnotatedWith(annotation));
    }
}
