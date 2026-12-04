package com.moewadeul.common.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;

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
    private static final String API = "presentation";
    private static final String DOMAIN = "domain";
    private static final String INFRA = "infrastructure";
    private static final Set<String> LAYERS = Set.of(API, APPLICATION, DOMAIN, INFRA);

    private static final List<String> API_ANNOTATIONS = List.of(
            "org.springframework.stereotype.Controller",
            "org.springframework.web.bind.annotation.ControllerAdvice",
            "org.springframework.web.bind.annotation.RequestMapping");
    private static final List<String> INFRA_ANNOTATIONS =
            List.of("org.apache.ibatis.annotations.Mapper", "org.springframework.stereotype.Repository");
    private static final List<String> DOMAIN_ANNOTATIONS =
            List.of("jakarta.persistence.Entity", "jakarta.persistence.Embeddable");
    private static final List<String> APPLICATION_ANNOTATIONS = List.of("org.springframework.stereotype.Service");
    private static final List<String> INFRA_SUFFIXES = List.of("JpaRepository", "Row", "Client", "Adapter", "Mapper");
    private static final List<String> API_SUFFIXES = List.of("Request", "Response");
    private static final List<String> APPLICATION_SUFFIXES =
            List.of("Service", "Command", "Result", "Scheduler", "Item", "Summary", "View", "Query");
    private static final String COMPONENT = "org.springframework.stereotype.Component";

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
    private static final List<String> EXTERNAL_ADAPTER_PACKAGES = List.of("storage", "mail");
    private static final List<String> PERSISTENCE_NAME_SUFFIXES = List.of("Repository", "Mapper");
    private static final List<String> TRANSACTIONAL_TYPES =
            List.of("org.springframework.transaction.annotation.Transactional", "jakarta.transaction.Transactional");

    private ArchitectureRules() {}

    /** 다른 계층 규칙은 계층을 패키지 이름으로 읽어서, 계층 패키지 밖의 클래스는 이 규칙만 잡는다. */
    public static ArchRule layerPlacementRule(String rootPackage) {
        Scope scope = new Scope(rootPackage);
        return scope.moduleClasses()
                .should(sitInLayerPackageMatchingRole(scope))
                .as("모듈의 클래스는 <모듈>.<기능>.<계층> 패키지에 두고, 계층은 클래스의 역할과 같다")
                .allowEmptyShould(true);
    }

    public static ArchRule featureCycleRule(String rootPackage) {
        Scope scope = new Scope(rootPackage);
        return scope.moduleClasses()
                .should(FeatureCycles.notFormCycles(scope::featureOf))
                .as("같은 모듈 안의 기능 패키지는 서로 순환해서 의존하지 않는다")
                .allowEmptyShould(true);
    }

    public static ArchRule domainIndependenceRule(String rootPackage) {
        Scope scope = new Scope(rootPackage);
        return scope.moduleClasses()
                .should(noDependency(
                        scope,
                        "keep domain independent of presentation, application and infrastructure",
                        (source, dep) -> {
                            if (!DOMAIN.equals(source.sourceLayer())) {
                                return Optional.empty();
                            }
                            return scope.locate(dep.getTargetClass())
                                    .filter(t -> t.module().equals(source.module()) || COMMON.equals(t.module()))
                                    .filter(t -> API.equals(t.layer())
                                            || APPLICATION.equals(t.layer())
                                            || INFRA.equals(t.layer()))
                                    .map(t -> "domain 은(는) " + t.module() + " 의 " + t.layer() + " 에 의존할 수 없다");
                        }))
                .as("domain 계층은 presentation·application·infrastructure 계층에 의존하지 않는다")
                .allowEmptyShould(true);
    }

    public static ArchRule apiPersistenceRule(String rootPackage) {
        Scope scope = new Scope(rootPackage);
        return scope.moduleClasses()
                .should(noDependency(scope, "keep presentation away from persistence", (source, dep) -> {
                    if (!API.equals(source.sourceLayer())) {
                        return Optional.empty();
                    }
                    return persistenceReason(scope, dep.getTargetClass());
                }))
                .as("presentation 계층은 영속 계층을 직접 쓰지 않는다")
                .allowEmptyShould(true);
    }

    public static ArchRule applicationJpaRepositoryRule(String rootPackage) {
        Scope scope = new Scope(rootPackage);
        return scope.moduleClasses()
                .should(noDependency(scope, "keep application away from JpaRepository", (source, dep) -> {
                    if (!APPLICATION.equals(source.sourceLayer())) {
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

    public static ArchRule apiExternalAdapterRule(String rootPackage) {
        Scope scope = new Scope(rootPackage);
        return scope.moduleClasses()
                .should(noDependency(scope, "keep presentation away from external adapters", (source, dep) -> {
                    if (!API.equals(source.sourceLayer())) {
                        return Optional.empty();
                    }
                    String packageName = dep.getTargetClass().getPackageName();
                    return EXTERNAL_ADAPTER_PACKAGES.stream()
                            .map(name -> rootPackage + "." + COMMON + "." + name)
                            .filter(prefix -> packageName.equals(prefix) || packageName.startsWith(prefix + "."))
                            .findFirst()
                            .map(prefix -> "presentation 은(는) " + prefix + " 패키지를 쓸 수 없다(application 결과로 받는다)");
                }))
                .as("presentation 계층은 common.storage·common.mail 을 직접 쓰지 않는다")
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
                .should(scheduledMethodsUseJobRunner())
                .as("@Scheduled 메서드는 ScheduledJobRunner 를 거쳐 실패 수를 센다")
                .allowEmptyShould(true);
    }

    public static ArchRule scheduledTaskRegistrarUsesRunnerRule(String rootPackage) {
        Scope scope = new Scope(rootPackage);
        return scope.moduleClasses()
                .should(registrarTasksUseJobRunner())
                .as("ScheduledTaskRegistrar 로 작업을 등록하는 클래스는 ScheduledJobRunner 를 거쳐 실패 수를 센다")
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
                .as("common 은 DB 표를 갖지 않는다(엔티티·JPA 저장소·MyBatis 매퍼가 없다)")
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
                .as("운영 코드는 주입받은 Clock 으로만 시각을 읽는다(ClockConfig 만 시스템 시계를 만든다)")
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
                .as("관리자 API 응답에는 이메일·전화번호·연락 수단·연계정보 필드를 두지 않고, 필드를 알 수 없는 타입도 두지 않는다")
                .allowEmptyShould(true);
    }

    private static Optional<String> persistenceReason(Scope scope, JavaClass target) {
        Optional<Location> location = scope.locate(target);
        if (location.isPresent() && INFRA.equals(location.get().layer())) {
            return Optional.of("presentation 은(는) infrastructure 계층의 클래스를 쓸 수 없다");
        }
        if (location.isPresent() && hasPersistenceName(target)) {
            return Optional.of("presentation 은(는) Repository·Mapper 클래스를 쓸 수 없다");
        }
        if (target.isAssignableTo(SPRING_DATA_REPOSITORY)) {
            return Optional.of("presentation 은(는) Spring Data 리포지토리를 쓸 수 없다");
        }
        return Optional.empty();
    }

    private static boolean hasPersistenceName(JavaClass target) {
        return PERSISTENCE_NAME_SUFFIXES.stream()
                .anyMatch(suffix -> target.getSimpleName().endsWith(suffix));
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

    private static ArchCondition<JavaClass> sitInLayerPackageMatchingRole(Scope scope) {
        return new ArchCondition<>("sit in a layer package that matches the class role") {
            @Override
            public void check(JavaClass item, ConditionEvents events) {
                Optional<Location> location = scope.locate(item);
                if (location.isEmpty()
                        || location.get().shared()
                        || item.getSimpleName().equals(PACKAGE_INFO)) {
                    return;
                }
                String layer = location.get().layer();
                String role = roleLayer(topLevelOf(item));
                if (!LAYERS.contains(layer)) {
                    events.add(SimpleConditionEvent.violated(
                            item,
                            "계층 패키지(presentation·application·domain·infrastructure) 밖에 있다: " + item.getName()
                                    + " (역할로는 " + role + ")"));
                } else if (!layer.equals(role)) {
                    events.add(SimpleConditionEvent.violated(
                            item, "역할은 " + role + " 인데 " + layer + " 패키지에 있다: " + item.getName()));
                }
            }
        };
    }

    private static ArchCondition<JavaClass> scheduledMethodsUseJobRunner() {
        return new ArchCondition<>("call ScheduledJobRunner from every @Scheduled method") {
            @Override
            public void check(JavaClass item, ConditionEvents events) {
                for (JavaMethod method : item.getMethods()) {
                    boolean scheduled = method.isAnnotatedWith(SCHEDULED) || method.isAnnotatedWith(SCHEDULES);
                    boolean viaRunner = method.getMethodCallsFromSelf().stream()
                            .anyMatch(call -> call.getTargetOwner().getName().equals(SCHEDULED_JOB_RUNNER)
                                    && JOB_RUNNER_ENTRY_METHODS.contains(call.getName()));
                    if (scheduled && !viaRunner) {
                        events.add(SimpleConditionEvent.violated(
                                method,
                                "@Scheduled 메서드가 ScheduledJobRunner 를 거치지 않아 실패가 moewadeul.scheduled.job.failures 에 잡히지 않는다: "
                                        + method.getFullName()));
                    }
                }
            }
        };
    }

    private static ArchCondition<JavaClass> registrarTasksUseJobRunner() {
        return new ArchCondition<>(
                "call ScheduledJobRunner from every class registering tasks on ScheduledTaskRegistrar") {
            @Override
            public void check(JavaClass item, ConditionEvents events) {
                boolean registers = item.getMethodCallsFromSelf().stream()
                        .anyMatch(call -> call.getTargetOwner().getName().equals(SCHEDULED_TASK_REGISTRAR)
                                && call.getName().startsWith("add")
                                && call.getName().endsWith("Task"));
                boolean viaRunner = item.getMethodCallsFromSelf().stream()
                        .anyMatch(call -> call.getTargetOwner().getName().equals(SCHEDULED_JOB_RUNNER)
                                && JOB_RUNNER_ENTRY_METHODS.contains(call.getName()));
                if (registers && !viaRunner) {
                    events.add(SimpleConditionEvent.violated(
                            item,
                            "ScheduledTaskRegistrar 로 등록한 작업이 ScheduledJobRunner 를 거치지 않아 실패가 moewadeul.scheduled.job.failures 에 잡히지 않는다: "
                                    + item.getName()));
                }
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
        return SPRING_DATA_OPEN_REPOSITORIES.stream().anyMatch(type::isAssignableTo);
    }

    private static JavaClass topLevelOf(JavaClass javaClass) {
        JavaClass top = javaClass;
        while (top.getEnclosingClass().isPresent()) {
            top = top.getEnclosingClass().get();
        }
        return top;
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

    private static boolean hasAnyAnnotation(JavaClass type, List<String> annotations) {
        return annotations.stream()
                .anyMatch(annotation -> type.isAnnotatedWith(annotation) || type.isMetaAnnotatedWith(annotation));
    }

    private static boolean hasAnySuffix(JavaClass type, List<String> suffixes) {
        return suffixes.stream().anyMatch(suffix -> type.getSimpleName().endsWith(suffix));
    }

    /**
     * 클래스가 어느 계층 패키지에 있어야 하는지 정하는 표다. 계층 패키지가 없는 common 은 이 표로 계층을 읽는다. 애너테이션을 이름보다 먼저 보고,
     * 어디에도 맞지 않으면 규칙이 가장 엄한 domain 으로 본다. Spring Data 저장소는 쓰는 메서드만 고른 Repository 상속이면 애그리거트 저장소라 domain 이고,
     * CrudRepository·PagingAndSortingRepository·JpaRepository 처럼 메서드를 통째로 여는 상속이면 infrastructure 다.
     */
    private static String roleLayer(JavaClass type) {
        if (hasAnyAnnotation(type, API_ANNOTATIONS)) {
            return API;
        }
        if (hasAnyAnnotation(type, INFRA_ANNOTATIONS) || opensAllMethods(type)) {
            return INFRA;
        }
        if (type.isAssignableTo(SPRING_DATA_REPOSITORY)) {
            return DOMAIN;
        }
        if (hasAnyAnnotation(type, DOMAIN_ANNOTATIONS)) {
            return DOMAIN;
        }
        if (hasAnyAnnotation(type, APPLICATION_ANNOTATIONS)) {
            return APPLICATION;
        }
        if (hasAnySuffix(type, INFRA_SUFFIXES)) {
            return INFRA;
        }
        if (hasAnySuffix(type, API_SUFFIXES)) {
            return API;
        }
        if (hasAnySuffix(type, APPLICATION_SUFFIXES)) {
            return APPLICATION;
        }
        if (hasAnyAnnotation(type, List.of(COMPONENT))) {
            return APPLICATION;
        }
        return DOMAIN;
    }

    /**
     * common 은 모든 모듈이 함께 쓰는 공유 커널이다. 도착점으로는 역할로 읽어서 모듈의 domain·presentation 이 common 의 바깥 역할에 기대지 못하게
     * 하고, 출발점으로는 계층 규칙에서 뺀다. 기록기처럼 application 과 infra 가 한 클래스에 섞인 기술 부품이 많기 때문이다.
     * 대신 common 에는 @Transactional 을 두지 못하고(isApplication), 모듈의 포트를 구현하면 어댑터로 본다(isAdapter).
     */
    private record Location(String module, String layer) {

        boolean shared() {
            return COMMON.equals(module);
        }

        String sourceLayer() {
            return shared() ? "" : layer;
        }

        boolean isApplication() {
            return !shared() && APPLICATION.equals(layer);
        }

        boolean isAdapter() {
            return shared() || INFRA.equals(layer);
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
            if (COMMON.equals(module)) {
                return Optional.of(new Location(module, roleLayer(topLevelOf(javaClass))));
            }
            String layer = segments.length == 3 ? segments[2] : "";
            return Optional.of(new Location(module, layer));
        }

        /** 모듈 클래스가 속한 <모듈>.<기능>이다. common 과 기능 패키지 밖의 클래스는 비어 있다. */
        Optional<String> featureOf(JavaClass javaClass) {
            String prefix = rootPackage + ".";
            String packageName = javaClass.getPackageName();
            if (!packageName.startsWith(prefix)) {
                return Optional.empty();
            }
            String[] segments = packageName.substring(prefix.length()).split("\\.");
            if (COMMON.equals(segments[0]) || segments.length < 2) {
                return Optional.empty();
            }
            return Optional.of(segments[0] + "." + segments[1]);
        }

        GivenClassesConjunction moduleClasses() {
            return classes()
                    .that(DescribedPredicate.describe(
                            "are located in a module under " + rootPackage,
                            javaClass -> locate(javaClass).isPresent()));
        }
    }
}
