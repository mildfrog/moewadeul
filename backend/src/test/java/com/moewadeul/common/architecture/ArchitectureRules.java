package com.moewadeul.common.architecture;

import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideOutsideOfPackage;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.Dependency;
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
import com.tngtech.archunit.lang.ConditionEvent;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import com.tngtech.archunit.lang.syntax.elements.GivenClassesConjunction;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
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
    private static final String JPA_REPOSITORY_SUFFIX = "JpaRepository";
    private static final List<String> TRANSACTIONAL_TYPES =
            List.of("org.springframework.transaction.annotation.Transactional", "jakarta.transaction.Transactional");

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
                                + " 상속한 저장소는 infrastructure 에 둔다");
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
                .as(
                        "계층은 presentation → application → domain 방향으로만 의존하고, presentation 은 저장소와 common.storage·common.mail 을 쓰지 않는다")
                .allowEmptyShould(true);
    }

    public static ArchRule featureCycleRule(String rootPackage) {
        return slices().matching(rootPackage + ".(*).(*)..")
                .namingSlices("$1.$2")
                .that(DescribedPredicate.describe(
                        "are module features", slice -> !slice.getDescription().startsWith(COMMON + ".")))
                .should()
                .beFreeOfCycles()
                .allowEmptyShould(true);
    }

    public static ArchRule applicationJpaRepositoryRule(String rootPackage) {
        Scope scope = new Scope(rootPackage);
        return scope.moduleClasses()
                .should(noDependency(scope, "keep application away from JpaRepository", (source, dep) -> {
                    if (!APPLICATION.equals(source.layer())) {
                        return Optional.empty();
                    }
                    JavaClass target = dep.getTargetClass();
                    if (target.getSimpleName().endsWith(JPA_REPOSITORY_SUFFIX) || opensAllMethods(target)) {
                        return Optional.of("application 은(는) CRUD 전체를 여는 *JpaRepository 를 쓸 수 없다(domain 저장소를 쓴다)");
                    }
                    return Optional.empty();
                }))
                .as("application 계층은 domain 저장소를 쓰고 *JpaRepository를 직접 쓰지 않는다")
                .allowEmptyShould(true);
    }

    public static ArchRule transactionalPlacementRule(String rootPackage) {
        Scope scope = new Scope(rootPackage);
        return scope.moduleClasses()
                .should(transactionalOnlyInApplication(scope))
                .as("@Transactional 은 application 계층에만 둔다")
                .allowEmptyShould(true);
    }

    public static ArchRule proxiedInterfaceSignatureRule(String rootPackage) {
        Scope scope = new Scope(rootPackage);
        return scope.moduleClasses()
                .and(DescribedPredicate.describe(
                        "are public interfaces that MyBatis or Spring Data implements with a JDK proxy",
                        ArchitectureRules::isPublicProxiedInterface))
                .should(exposeOnlyPublicTypes(rootPackage))
                .as("JDK 프록시가 구현하는 public 매퍼·저장소의 메서드 시그니처에는 public 타입만 쓴다")
                .allowEmptyShould(true);
    }

    public static ArchRule scheduledJobsRunThroughRunnerRule(String rootPackage) {
        Scope scope = new Scope(rootPackage);
        return scope.moduleClasses()
                .should(scheduledWorkUsesJobRunner())
                .as("@Scheduled 메서드와 ScheduledTaskRegistrar 로 등록한 작업은 ScheduledJobRunner 를 거쳐 실패 수를 센다")
                .allowEmptyShould(true);
    }

    public static ArchRule commonOwnsNoTablesRule(String rootPackage) {
        return commonClasses(rootPackage)
                .should(new ArchCondition<>("not own a table") {
                    @Override
                    public void check(JavaClass item, ConditionEvents events) {
                        if (hasAnyAnnotation(item, List.of(ENTITY, MYBATIS_MAPPER))
                                || item.isAssignableTo(SPRING_DATA_REPOSITORY)) {
                            events.add(SimpleConditionEvent.violated(
                                    item, item.getName() + " 는 common 에서 표를 다룬다. 표를 가진 기능은 모듈로 만든다"));
                        }
                    }
                })
                .as("common 은 DB 표를 갖지 않는다")
                .allowEmptyShould(true);
    }

    private static GivenClassesConjunction commonClasses(String rootPackage) {
        Scope scope = new Scope(rootPackage);
        return scope.moduleClasses()
                .and(DescribedPredicate.describe(
                        "are in common",
                        javaClass -> !javaClass.getSimpleName().equals(PACKAGE_INFO)
                                && scope.locate(javaClass)
                                        .filter(l -> COMMON.equals(l.module()))
                                        .isPresent()));
    }

    public static ArchRule noImplicitSystemClockRule(String rootPackage) {
        Scope scope = new Scope(rootPackage);
        return scope.moduleClasses()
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
        Scope scope = new Scope(rootPackage);
        return scope.moduleClasses()
                .should(AdminResponseRules.exposeNoPersonalContact(
                        javaClass -> scope.locate(javaClass).isPresent(), exemptions))
                .as("관리자 API 응답에는 회원의 이메일·연락 수단·연계정보 필드가 없다")
                .allowEmptyShould(true);
    }

    private static ArchCondition<JavaClass> noDependency(Scope scope, String description, DependencyJudge judge) {
        return new ArchCondition<>(description) {
            @Override
            public void check(JavaClass item, ConditionEvents events) {
                Optional<Location> source = scope.locate(item);
                if (source.isEmpty()) {
                    return;
                }
                for (Dependency dependency : item.getDirectDependenciesFromSelf()) {
                    judge.violation(source.get(), dependency)
                            .ifPresent(reason -> events.add(SimpleConditionEvent.violated(
                                    dependency, reason + ": " + dependency.getDescription())));
                }
            }
        };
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

    private static ArchCondition<JavaClass> transactionalOnlyInApplication(Scope scope) {
        return new ArchCondition<>("use @Transactional only in application") {
            @Override
            public void check(JavaClass item, ConditionEvents events) {
                boolean inApplication =
                        scope.locate(item).map(Location::isApplication).orElse(true);
                if (inApplication) {
                    return;
                }
                if (isTransactional(item)) {
                    events.add(violation(item, item.getName()));
                }
                item.getCodeUnits().stream()
                        .filter(ArchitectureRules::isTransactional)
                        .forEach(unit -> events.add(violation(item, unit.getFullName())));
            }

            private ConditionEvent violation(JavaClass item, String where) {
                return SimpleConditionEvent.violated(
                        item, "application 계층 밖에서 @Transactional 을 쓴다: " + where + " (" + item.getName() + ")");
            }
        };
    }

    private static boolean isTransactional(CanBeAnnotated element) {
        return TRANSACTIONAL_TYPES.stream()
                .anyMatch(type -> element.isAnnotatedWith(type) || element.isMetaAnnotatedWith(type));
    }

    @FunctionalInterface
    private interface DependencyJudge {

        Optional<String> violation(Location source, Dependency dependency);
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

    /** common 은 계층 패키지가 없어 계층을 비워 두고, @Transactional 은 어느 쪽에서도 application 의 것만 인정한다. */
    private record Location(String module, String layer) {

        boolean isApplication() {
            return !COMMON.equals(module) && APPLICATION.equals(layer);
        }
    }

    private record Scope(String rootPackage) {

        Optional<Location> locate(JavaClass javaClass) {
            String prefix = rootPackage + ".";
            String packageName = javaClass.getPackageName();
            if (!packageName.startsWith(prefix)) {
                return Optional.empty();
            }
            String[] segments = packageName.substring(prefix.length()).split("\\.");
            String module = segments[0];
            String layer = !COMMON.equals(module) && segments.length == 3 ? segments[2] : "";
            return Optional.of(new Location(module, layer));
        }

        GivenClassesConjunction moduleClasses() {
            return classes()
                    .that(DescribedPredicate.describe(
                            "are located in a module under " + rootPackage,
                            javaClass -> locate(javaClass).isPresent()));
        }
    }
}
