package com.moewadeul.common.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.Dependency;
import com.tngtech.archunit.core.domain.JavaAccess;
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

    static final List<String> MODULES = List.of(
            "member",
            "trust",
            "spot",
            "publicdata",
            "weather",
            "content",
            "basecamp",
            "program",
            "notification",
            "outbox",
            "trip",
            "aisearch",
            "admin",
            "idempotency",
            "moderation",
            "metrics",
            "spotdetail",
            COMMON);

    static final Map<String, Set<String>> ALLOWED_DEPENDENCIES = Map.ofEntries(
            Map.entry("aisearch", Set.of("metrics", "member")),
            Map.entry("basecamp", Set.of("spot", "idempotency", "outbox", "member")),
            Map.entry("idempotency", Set.of("member")),
            Map.entry("content", Set.of("spot", "idempotency", "moderation", "outbox", "admin", "member")),
            Map.entry("member", Set.of("outbox", "admin")),
            Map.entry("moderation", Set.of("admin")),
            Map.entry("notification", Set.of("metrics", "outbox", "member")),
            Map.entry("outbox", Set.of("metrics")),
            Map.entry("program", Set.of("trust", "spot", "idempotency", "outbox", "admin", "member")),
            Map.entry("publicdata", Set.of("spot", "admin")),
            Map.entry("spot", Set.of("moderation", "admin", "member")),
            Map.entry(
                    "spotdetail",
                    Set.of("spot", "weather", "basecamp", "program", "content", "trip", "publicdata", "member")),
            Map.entry("trip", Set.of("spot", "idempotency", "member")),
            Map.entry("trust", Set.of("member", "moderation", "outbox", "admin", "basecamp")));

    /**
     * 생산 모듈 → 이벤트 이름 → 처리 모듈이다. outbox 이벤트는 문자열 이름으로만 이어져 ArchUnit 의존 그래프에 보이지 않는다.
     * 05 4절 그림의 점선 의존이 이 표다. 표에 줄을 더하는 것은 모듈 사이에 새 의존이 생긴다는 뜻이다.
     */
    static final Map<String, Map<String, Set<String>>> ALLOWED_EVENT_FLOWS = Map.of(
            "basecamp",
                    Map.of(
                            "BASECAMP_APPLIED", Set.of("notification"),
                            "BASECAMP_APPROVED", Set.of("notification"),
                            "BASECAMP_REJECTED", Set.of("notification"),
                            "BASECAMP_KICKED", Set.of("notification"),
                            "BASECAMP_MEMBER_CHANGED", Set.of("notification"),
                            "BASECAMP_CONFIRMED", Set.of("notification"),
                            "BASECAMP_CANCELED", Set.of("notification"),
                            "BASECAMP_COMPLETED", Set.of("notification")),
            "program",
                    Map.of(
                            "PROGRAM_APPLICATION_CONFIRMED", Set.of("notification"),
                            "PROGRAM_APPLICATION_CANCELED", Set.of("notification"),
                            "PROGRAM_APPLICATION_EXPIRED", Set.of("notification"),
                            "PROGRAM_SEAT_RELEASED", Set.of("notification")),
            "trust",
                    Map.of(
                            "MEMBER_REPORT_RESOLVED", Set.of("notification"),
                            "SANCTION_CONFIRMED", Set.of("notification"),
                            "SANCTION_BASECAMP_CLEANUP", Set.of("basecamp"),
                            "SANCTION_PROGRAM_CLEANUP", Set.of("program"),
                            "WITHDRAWAL_BASECAMP_CLEANUP", Set.of("basecamp"),
                            "WITHDRAWAL_PROGRAM_CLEANUP", Set.of("program"),
                            "WITHDRAWAL_MEMORY_CLEANUP", Set.of("content")),
            "member",
                    Map.of(
                            "MEMBER_SESSION_CLEANUP", Set.of("member"),
                            "PASSWORD_RESET_REQUESTED", Set.of("member"),
                            "EMAIL_VERIFICATION_REQUESTED", Set.of("member")));

    /**
     * 관리자 응답에서 필드를 알 수 없는 타입을 받아 주는 자리다. 키는 그 타입을 들고 있는 필드의 전체 이름이고 값은 받아 주는 이유다.
     * 어떤 위반에도 맞지 않는 키가 남으면 규칙이 실패한다.
     */
    static final Map<String, String> ADMIN_RESPONSE_EXEMPTIONS = Map.of(
            "com.moewadeul.admin.audit.presentation.AuditLogResponse.detail",
            "감사 기록 상세는 관리자 행위의 대상 정보를 담는 자유 형식 JSON이라 필드 이름으로 볼 수 없다");

    private static final String APPLIER_SUFFIX = "Applier";
    private static final String PACKAGE_INFO = "package-info";

    private static final String APPLICATION = "application";
    private static final String API = "presentation";
    private static final String DOMAIN = "domain";
    private static final String INFRA = "infrastructure";
    private static final Set<String> LAYERS = Set.of(API, APPLICATION, DOMAIN, INFRA);

    // 뿌리 패키지 기준 이름이라 규칙 시험 픽스처가 자기 뿌리 아래에 같은 애너테이션을 둘 수 있다.
    private static final String MODULE_API = "common.module.ModuleApi";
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
            List.of("Service", "Applier", "Command", "Result", "Scheduler", "Item", "Summary", "View", "Query");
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

    private static final String SERVICE_SUFFIX = "Service";
    private static final String OUTSIDE_TRANSACTION = "com.moewadeul.common.transaction.OutsideTransaction";
    private static final String OUTSIDE_TRANSACTION_GUARD = "require";

    private static final String MYBATIS_MAPPER = "org.apache.ibatis.annotations.Mapper";
    private static final String ENTITY = "jakarta.persistence.Entity";
    private static final String SPRING_DATA_REPOSITORY = "org.springframework.data.repository.Repository";
    private static final String JPA_REPOSITORY_SUFFIX = "JpaRepository";
    private static final String DOMAIN_PORT_SUFFIX = "Repository";
    private static final List<String> EXTERNAL_ADAPTER_PACKAGES = List.of("storage", "mail");
    private static final List<String> PERSISTENCE_NAME_SUFFIXES = List.of("Repository", "Mapper");
    private static final List<String> TRANSACTIONAL_TYPES =
            List.of("org.springframework.transaction.annotation.Transactional", "jakarta.transaction.Transactional");

    private ArchitectureRules() {}

    public static ArchRule moduleDependencyRule(String rootPackage) {
        Scope scope = new Scope(rootPackage);
        return scope.moduleClasses()
                .should(registeredModule(scope))
                .andShould(noDependency(scope, "follow the allowed module dependency directions", (source, dep) -> {
                    Optional<Location> target = scope.locate(dep.getTargetClass());
                    return target.filter(t -> !isAllowedDirection(source.module(), t.module()))
                            .map(t -> "모듈 " + source.module() + " 은(는) 모듈 " + t.module() + " 에 의존할 수 없다");
                }))
                .as("모듈은 허용된 방향으로만 의존한다")
                .allowEmptyShould(true);
    }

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

    public static ArchRule crossModuleAccessRule(String rootPackage) {
        Scope scope = new Scope(rootPackage);
        return scope.moduleClasses()
                .should(noDependency(
                        scope,
                        "access other modules only through @ModuleApi",
                        (source, dep) -> scope.locate(dep.getTargetClass())
                                .filter(t -> !t.module().equals(source.module()))
                                .filter(t -> !COMMON.equals(t.module()))
                                .filter(t -> !scope.isModulePublic(dep.getTargetClass()))
                                .map(t -> "모듈 " + t.module() + " 은(는) @ModuleApi 를 붙인 클래스로만 접근할 수 있다(대상 계층: "
                                        + t.layer() + ")")))
                .as("다른 모듈은 @ModuleApi 를 붙인 클래스로만 접근한다")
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
                    if (target.getSimpleName().endsWith(JPA_REPOSITORY_SUFFIX)
                            || target.isAssignableTo(SPRING_DATA_REPOSITORY)) {
                        return Optional.of("application 은(는) *JpaRepository 를 직접 쓸 수 없다(domain 저장소 포트를 거친다)");
                    }
                    return Optional.empty();
                }))
                .as("application 계층은 *JpaRepository를 직접 쓰지 않는다")
                .allowEmptyShould(true);
    }

    public static ArchRule domainPortRule(String rootPackage) {
        Scope scope = new Scope(rootPackage);
        return scope.moduleClasses()
                .should(domainPortsAreRepositories(scope))
                .as("domain 계층에는 저장소가 아닌 외부 포트를 두지 않는다")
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

    public static ArchRule applierVisibilityRule(String rootPackage) {
        Scope scope = new Scope(rootPackage);
        return scope.moduleClasses()
                .should(applierNotPublic())
                .as("*Applier 는 package-private 이다")
                .allowEmptyShould(true);
    }

    public static ArchRule publicClassesAreUsedOutsideTheirPackageRule(String rootPackage) {
        return publicClassesAreUsedOutsideTheirPackageRule(rootPackage, DescribedPredicate.alwaysTrue());
    }

    /** subjects 로 검사 대상을 운영 클래스로 좁히고 테스트 클래스는 사용처로만 세게 할 수 있다. */
    public static ArchRule publicClassesAreUsedOutsideTheirPackageRule(
            String rootPackage, DescribedPredicate<? super JavaClass> subjects) {
        Scope scope = new Scope(rootPackage);
        return scope.moduleClasses()
                .and(subjects)
                .and(DescribedPredicate.describe(
                        "are public top-level classes",
                        javaClass -> javaClass.isTopLevelClass()
                                && javaClass.getModifiers().contains(JavaModifier.PUBLIC)
                                && !javaClass.getSimpleName().equals(PACKAGE_INFO)))
                .should(beUsedOutsideOwnPackage())
                .as("모듈의 public 최상위 클래스는 자기 패키지 밖에서 쓰인다")
                .allowEmptyShould(true);
    }

    public static ArchRule proxiedInterfaceSignatureRule(String rootPackage) {
        Scope scope = new Scope(rootPackage);
        return scope.moduleClasses()
                .and(DescribedPredicate.describe(
                        "are public interfaces that MyBatis or Spring Data implements with a JDK proxy",
                        javaClass -> javaClass.isInterface()
                                && isAccessibleEverywhere(javaClass)
                                && (hasAnyAnnotation(javaClass, List.of(MYBATIS_MAPPER))
                                        || javaClass.isAssignableTo(SPRING_DATA_REPOSITORY))))
                .should(exposeOnlyPublicTypes(rootPackage))
                .as("JDK 프록시가 구현하는 public 매퍼·저장소의 메서드 시그니처에는 public 타입만 쓴다")
                .allowEmptyShould(true);
    }

    public static ArchRule applierCallerRule(String rootPackage) {
        Scope scope = new Scope(rootPackage);
        return scope.moduleClasses()
                .should(appliersCalledOnlyFromGuardedServices())
                .as("*Applier 는 OutsideTransaction 가드를 둔 같은 패키지의 *Service 만 부른다")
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

    public static ArchRule commonHasNoSchedulerRule(String rootPackage) {
        Scope scope = new Scope(rootPackage);
        return scope.moduleClasses()
                .and(DescribedPredicate.describe(
                        "are in common",
                        javaClass -> scope.locate(javaClass)
                                .filter(l -> COMMON.equals(l.module()))
                                .isPresent()))
                .should(notRegisterSchedules())
                .as("자기 스케줄러가 있는 기능은 common 이 아니라 최상위 모듈로 만든다")
                .allowEmptyShould(true);
    }

    /** common 의 하위 패키지는 기술 부품이거나, 여러 모듈이 함께 쓰는 값만 담은 공유 커널이다. 새 패키지는 둘 중 어디인지 정해 표에 올린다. */
    static final Set<String> COMMON_TECHNICAL_PACKAGES = Set.of(
            "batch",
            "error",
            "external",
            "logging",
            "mail",
            "module",
            "openapi",
            "paging",
            "patch",
            "ratelimit",
            "retry",
            "scheduling",
            "security",
            "storage",
            "time",
            "trace",
            "transaction",
            "web");

    static final Set<String> COMMON_SHARED_KERNEL_PACKAGES = Set.of("event", "image", "profile", "schedule");

    public static ArchRule commonPackageClassificationRule(String rootPackage) {
        return commonClasses(rootPackage)
                .should(new ArchCondition<>("be in a classified common package") {
                    @Override
                    public void check(JavaClass item, ConditionEvents events) {
                        String subPackage = commonSubPackage(rootPackage, item);
                        if (!COMMON_TECHNICAL_PACKAGES.contains(subPackage)
                                && !COMMON_SHARED_KERNEL_PACKAGES.contains(subPackage)) {
                            events.add(SimpleConditionEvent.violated(
                                    item, item.getName() + " 의 common." + subPackage + " 는 기술 패키지 표에도 공유 커널 표에도 없다"));
                        }
                    }
                })
                .as("common 의 하위 패키지는 기술 패키지 표나 공유 커널 표에 올라 있다")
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

    public static ArchRule sharedKernelHoldsOnlyValuesRule(String rootPackage) {
        return commonClasses(rootPackage)
                .and(DescribedPredicate.describe(
                        "are in the shared kernel",
                        javaClass -> COMMON_SHARED_KERNEL_PACKAGES.contains(commonSubPackage(rootPackage, javaClass))))
                .should(new ArchCondition<>("not be a Spring bean") {
                    @Override
                    public void check(JavaClass item, ConditionEvents events) {
                        if (hasAnyAnnotation(item, List.of(COMPONENT))) {
                            events.add(SimpleConditionEvent.violated(
                                    item, item.getName() + " 는 공유 커널에 있는 스프링 빈이다. 동작을 가진 기능은 모듈로 만든다"));
                        }
                    }
                })
                .as("common 의 공유 커널에는 값과 계약만 있고 스프링 빈이 없다")
                .allowEmptyShould(true);
    }

    public static ArchRule sharedKernelIsSharedRule(String rootPackage) {
        Scope scope = new Scope(rootPackage);
        return commonClasses(rootPackage)
                .and(DescribedPredicate.describe(
                        "are in the shared kernel",
                        javaClass -> COMMON_SHARED_KERNEL_PACKAGES.contains(commonSubPackage(rootPackage, javaClass))))
                .should(new ArchCondition<>("be used by two or more modules") {
                    private final Map<String, Set<String>> usersByTopLevel = new java.util.HashMap<>();

                    @Override
                    public void init(java.util.Collection<JavaClass> allObjectsToTest) {
                        usersByTopLevel.clear();
                        for (JavaClass type : allObjectsToTest) {
                            String topLevel = type.getName().split("\\$")[0];
                            type.getDirectDependenciesToSelf()
                                    .forEach(dependency -> scope.locate(dependency.getOriginClass())
                                            .map(Location::module)
                                            .filter(module -> !COMMON.equals(module))
                                            .ifPresent(module -> usersByTopLevel
                                                    .computeIfAbsent(topLevel, key -> new java.util.TreeSet<>())
                                                    .add(module)));
                        }
                    }

                    @Override
                    public void check(JavaClass item, ConditionEvents events) {
                        if (!item.isTopLevelClass() || item.getSimpleName().equals(PACKAGE_INFO)) {
                            return;
                        }
                        Set<String> users = usersByTopLevel.getOrDefault(item.getName(), Set.of());
                        if (users.size() < 2) {
                            events.add(SimpleConditionEvent.violated(
                                    item, item.getName() + " 는 공유 커널에 있지만 쓰는 모듈이 " + users + " 뿐이다. 그 모듈로 옮긴다"));
                        }
                    }
                })
                .as("common 의 공유 커널 클래스는 둘 이상의 모듈이 쓴다")
                .allowEmptyShould(true);
    }

    private static GivenClassesConjunction commonClasses(String rootPackage) {
        Scope scope = new Scope(rootPackage);
        return scope.moduleClasses()
                .and(DescribedPredicate.describe(
                        "are in common",
                        javaClass -> scope.locate(javaClass)
                                .filter(l -> COMMON.equals(l.module()))
                                .isPresent()));
    }

    private static String commonSubPackage(String rootPackage, JavaClass type) {
        String prefix = rootPackage + "." + COMMON + ".";
        String rest =
                type.getPackageName().startsWith(prefix) ? type.getPackageName().substring(prefix.length()) : "";
        int dot = rest.indexOf('.');
        return dot < 0 ? rest : rest.substring(0, dot);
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

    public static ArchRule eventFlowRule(String rootPackage) {
        return EventFlowRules.eventFlowRule(rootPackage, ALLOWED_EVENT_FLOWS);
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

    private static boolean isAllowedDirection(String source, String target) {
        if (source.equals(target) || COMMON.equals(target)) {
            return true;
        }
        return ALLOWED_DEPENDENCIES.getOrDefault(source, Set.of()).contains(target);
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

    private static ArchCondition<JavaClass> registeredModule(Scope scope) {
        return new ArchCondition<>("belong to a registered module") {
            @Override
            public void check(JavaClass item, ConditionEvents events) {
                scope.locate(item)
                        .filter(location -> !MODULES.contains(location.module()))
                        .ifPresent(location -> events.add(SimpleConditionEvent.violated(
                                item,
                                "등록되지 않은 모듈 " + location.module() + " 의 클래스 " + item.getName()
                                        + " (ArchitectureRules.MODULES 에 등록해야 한다)")));
            }
        };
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

    private static ArchCondition<JavaClass> domainPortsAreRepositories(Scope scope) {
        return new ArchCondition<>("name every domain interface implemented by an adapter *Repository") {
            @Override
            public void check(JavaClass item, ConditionEvents events) {
                boolean domainInterface = item.isInterface()
                        && scope.locate(item)
                                .map(l -> DOMAIN.equals(l.sourceLayer()))
                                .orElse(false);
                if (!domainInterface || item.getSimpleName().endsWith(DOMAIN_PORT_SUFFIX)) {
                    return;
                }
                item.getAllSubclasses().stream()
                        .filter(sub ->
                                scope.locate(sub).map(Location::isAdapter).orElse(false))
                        .findFirst()
                        .ifPresent(sub -> events.add(SimpleConditionEvent.violated(
                                item,
                                "domain 인터페이스 " + item.getName() + " 을(를) 어댑터 " + sub.getName()
                                        + " 이(가) 구현한다. 저장소가 아닌 포트는 application 계층에 두고,"
                                        + " 여러 모듈이 쓰면 common 에 application 역할로 둔다")));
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

    private static ArchCondition<JavaClass> notRegisterSchedules() {
        return new ArchCondition<>("not declare @Scheduled methods or register tasks on ScheduledTaskRegistrar") {
            @Override
            public void check(JavaClass item, ConditionEvents events) {
                for (JavaMethod method : item.getMethods()) {
                    if (method.isAnnotatedWith(SCHEDULED) || method.isAnnotatedWith(SCHEDULES)) {
                        events.add(SimpleConditionEvent.violated(
                                method, "common 에 @Scheduled 메서드가 있다: " + method.getFullName()));
                    }
                }
                boolean registers = item.getMethodCallsFromSelf().stream()
                        .anyMatch(call -> call.getTargetOwner().getName().equals(SCHEDULED_TASK_REGISTRAR)
                                && call.getName().startsWith("add")
                                && call.getName().endsWith("Task"));
                if (registers) {
                    events.add(SimpleConditionEvent.violated(
                            item, "common 에서 ScheduledTaskRegistrar 로 작업을 등록한다: " + item.getName()));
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

    private static ArchCondition<JavaClass> applierNotPublic() {
        return new ArchCondition<>("not be public when named *Applier") {
            @Override
            public void check(JavaClass item, ConditionEvents events) {
                boolean applier = item.getSimpleName().endsWith(APPLIER_SUFFIX);
                if (applier && item.getModifiers().contains(JavaModifier.PUBLIC)) {
                    events.add(SimpleConditionEvent.violated(
                            item, "public Applier 는 서비스의 트랜잭션 밖 가드를 우회하게 한다: " + item.getName()));
                }
            }
        };
    }

    private static ArchCondition<JavaClass> beUsedOutsideOwnPackage() {
        return new ArchCondition<>("be used from another package") {
            @Override
            public void check(JavaClass item, ConditionEvents events) {
                String ownPackage = item.getPackageName();
                boolean usedOutside = item.getPackage().getClasses().stream()
                        .filter(member -> topLevelOf(member).equals(item))
                        .flatMap(member -> member.getDirectDependenciesToSelf().stream())
                        .anyMatch(dependency ->
                                !dependency.getOriginClass().getPackageName().equals(ownPackage));
                if (!usedOutside) {
                    events.add(SimpleConditionEvent.violated(item, "public 이지만 자기 패키지 밖에서 쓰이지 않는다: " + item.getName()));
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
                Set<JavaMethod> methods = new LinkedHashSet<>(item.getMethods());
                item.getAllRawInterfaces().stream()
                        .filter(type -> type.getPackageName().startsWith(rootPackage + "."))
                        .forEach(type -> methods.addAll(type.getMethods()));
                for (JavaMethod method : methods) {
                    if (method.getModifiers().contains(JavaModifier.STATIC)
                            || method.getModifiers().contains(JavaModifier.PRIVATE)) {
                        continue;
                    }
                    List<JavaType> signature = new ArrayList<>(method.getParameterTypes());
                    signature.add(method.getReturnType());
                    signature.addAll(method.getThrowsClause().getTypes());
                    Set<JavaClass> hidden = new LinkedHashSet<>();
                    Set<JavaType> visited = new HashSet<>();
                    signature.forEach(type -> collectHiddenTypes(type, hidden, visited));
                    hidden.forEach(type -> events.add(SimpleConditionEvent.violated(
                            item,
                            "public 프록시 인터페이스 " + item.getName() + " 의 " + method.getFullName()
                                    + " 이(가) public 이 아닌 타입을 쓴다: " + type.getName())));
                }
            }
        };
    }

    private static void collectHiddenTypes(JavaType type, Set<JavaClass> hidden, Set<JavaType> visited) {
        if (!visited.add(type)) {
            return;
        }
        switch (type) {
            case JavaParameterizedType parameterized -> {
                collectHiddenTypes(parameterized.toErasure(), hidden, visited);
                parameterized
                        .getActualTypeArguments()
                        .forEach(argument -> collectHiddenTypes(argument, hidden, visited));
            }
            case JavaWildcardType wildcard -> {
                wildcard.getUpperBounds().forEach(bound -> collectHiddenTypes(bound, hidden, visited));
                wildcard.getLowerBounds().forEach(bound -> collectHiddenTypes(bound, hidden, visited));
            }
            case JavaTypeVariable<?> variable ->
                variable.getUpperBounds().forEach(bound -> collectHiddenTypes(bound, hidden, visited));
            case JavaGenericArrayType array -> collectHiddenTypes(array.getComponentType(), hidden, visited);
            case JavaClass javaClass -> {
                JavaClass base = javaClass.isArray() ? javaClass.getBaseComponentType() : javaClass;
                if (!base.isPrimitive() && !isAccessibleEverywhere(base)) {
                    hidden.add(base);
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

    private static JavaClass topLevelOf(JavaClass javaClass) {
        JavaClass top = javaClass;
        while (top.getEnclosingClass().isPresent()) {
            top = top.getEnclosingClass().get();
        }
        return top;
    }

    private static ArchCondition<JavaClass> appliersCalledOnlyFromGuardedServices() {
        return new ArchCondition<>("be called only from a guarded *Service when named *Applier") {
            @Override
            public void check(JavaClass item, ConditionEvents events) {
                if (!item.getSimpleName().endsWith(APPLIER_SUFFIX)) {
                    return;
                }
                for (JavaAccess<?> access : item.getAccessesToSelf()) {
                    JavaClass owner = access.getOriginOwner();
                    if (owner.equals(item) || isGuardedPairService(item, owner)) {
                        continue;
                    }
                    events.add(SimpleConditionEvent.violated(
                            access, "*Applier 는 트랜잭션 밖을 확인하는 같은 패키지의 *Service 에서만 부른다: " + access.getDescription()));
                }
            }
        };
    }

    private static boolean isGuardedPairService(JavaClass applier, JavaClass owner) {
        return owner.getPackageName().equals(applier.getPackageName())
                && owner.getSimpleName().endsWith(SERVICE_SUFFIX)
                && callsOutsideTransactionGuard(owner);
    }

    private static boolean callsOutsideTransactionGuard(JavaClass owner) {
        return owner.getMethodCallsFromSelf().stream()
                .anyMatch(call -> call.getTargetOwner().getName().equals(OUTSIDE_TRANSACTION)
                        && call.getName().equals(OUTSIDE_TRANSACTION_GUARD));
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
     * 어디에도 맞지 않으면 규칙이 가장 엄한 domain 으로 본다.
     */
    private static String roleLayer(JavaClass type) {
        if (hasAnyAnnotation(type, API_ANNOTATIONS)) {
            return API;
        }
        if (hasAnyAnnotation(type, INFRA_ANNOTATIONS) || type.isAssignableTo(SPRING_DATA_REPOSITORY)) {
            return INFRA;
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

        boolean isModulePublic(JavaClass target) {
            return topLevelOf(target).isAnnotatedWith(rootPackage + "." + MODULE_API);
        }

        GivenClassesConjunction moduleClasses() {
            return classes()
                    .that(DescribedPredicate.describe(
                            "are located in a module under " + rootPackage,
                            javaClass -> locate(javaClass).isPresent()));
        }
    }
}
