package com.moewadeul.common.testsupport;

import static com.tngtech.archunit.base.DescribedPredicate.describe;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static org.assertj.core.api.Assertions.assertThat;

import com.tngtech.archunit.core.domain.JavaCall;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Phaser;
import java.util.stream.Collectors;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.platform.commons.support.AnnotationSupport;

class TestCodeConventionTest {

    private static final String SPRING_SECURITY_TEST_POST_PROCESSORS =
            "org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors";

    @Test
    @DisplayName("테스트 코드는 spring-security-test의 csrf()를 부르지 않고 TestCsrf.csrf()를 쓴다")
    void testsUseTestCsrfInsteadOfSpringSecurityCsrf() {
        JavaClasses testClasses = new ClassFileImporter()
                .withImportOption(new ImportOption.OnlyIncludeTests())
                .importPackages("com.moewadeul");

        noClasses()
                .should()
                .callMethodWhere(describe(
                        "spring-security-test의 csrf()",
                        (JavaCall<?> call) ->
                                call.getTargetOwner().getName().equals(SPRING_SECURITY_TEST_POST_PROCESSORS)
                                        && call.getTarget().getName().equals("csrf")))
                .because("csrf()는 공유 CsrfFilter의 토큰 저장소를 바꿔 다른 테스트의 XSRF-TOKEN 쿠키를 없앤다. TestCsrf.csrf()를 쓴다")
                .check(testClasses);
    }

    @Test
    @DisplayName("테스트 코드는 빈의 인터페이스를 모두 감싸는 프록시를 막기 위해 Class.getInterfaces() 를 부르지 않는다")
    void testsDoNotCallClassGetInterfaces() {
        JavaClasses testClasses = new ClassFileImporter()
                .withImportOption(new ImportOption.OnlyIncludeTests())
                .importPackages("com.moewadeul");

        noClasses()
                .should()
                .callMethod(Class.class, "getInterfaces")
                .because("package-private 저장소 인터페이스까지 감싸면 프록시의 method.invoke가 IllegalAccessException으로 실패하는데,"
                        + " 바이트코드 검사로는 드러나지 않고 동시성 테스트를 돌려야 보인다")
                .check(testClasses);
    }

    @Test
    @DisplayName("스레드를 여럿 띄우는 통합 테스트는 concurrency 태그를 달아 병렬 포크가 아닌 순차 실행에 둔다")
    void integrationTestsStartingThreadsAreTaggedConcurrency() {
        JavaClasses testClasses = new ClassFileImporter()
                .withImportOption(new ImportOption.OnlyIncludeTests())
                .importPackages("com.moewadeul");

        assertThat(untaggedThreadStartingIntegrationTests(testClasses))
                .as("CPU 경합에 타이밍이 흔들리지 않도록 @Tag(\"%s\")를 단다", CONCURRENCY_TAG)
                .isEmpty();
    }

    @Test
    @DisplayName(
            "ExecutorService 의존, 중첩 클래스의 Thread.ofVirtual 호출, new Thread 를 하는 통합 테스트를 찾고, 태그를 단 것과 통합 테스트가 아닌 것은 넘긴다")
    void threadStartingIntegrationTestsAreFound() {
        String root = "archfixture.concurrency";
        assertThat(untaggedThreadStartingIntegrationTests(new ClassFileImporter().importPackages(root)))
                .containsExactly(root + ".ExecutorProbe", root + ".NestedVirtualThreadProbe", root + ".NewThreadProbe");
    }

    static List<String> untaggedThreadStartingIntegrationTests(JavaClasses testClasses) {
        Map<String, List<JavaClass>> byTopLevel = testClasses.stream()
                .collect(Collectors.groupingBy(c -> c.getName().split("\\$")[0], TreeMap::new, Collectors.toList()));
        return byTopLevel.entrySet().stream()
                .filter(e -> testClasses.contain(e.getKey()))
                .filter(e -> testClasses.get(e.getKey()).isMetaAnnotatedWith(IntegrationTest.class))
                .filter(e -> e.getValue().stream().anyMatch(TestCodeConventionTest::startsThreads))
                .filter(e -> !isTaggedConcurrency(testClasses.get(e.getKey())))
                .map(Map.Entry::getKey)
                .toList();
    }

    private static boolean startsThreads(JavaClass testClass) {
        return testClass.getDirectDependenciesFromSelf().stream()
                        .map(dependency -> dependency.getTargetClass().getName())
                        .anyMatch(THREAD_STARTERS::contains)
                || testClass.getMethodCallsFromSelf().stream()
                        .anyMatch(call -> call.getTargetOwner().isEquivalentTo(Thread.class)
                                && THREAD_FACTORY_METHODS.contains(
                                        call.getTarget().getName()))
                || testClass.getConstructorCallsFromSelf().stream()
                        .anyMatch(call -> call.getTargetOwner().isEquivalentTo(Thread.class));
    }

    private static boolean isTaggedConcurrency(JavaClass testClass) {
        return AnnotationSupport.findRepeatableAnnotations(testClass.reflect(), Tag.class).stream()
                .anyMatch(tag -> tag.value().equals(CONCURRENCY_TAG));
    }

    private static final String CONCURRENCY_TAG = "concurrency";

    private static final Set<String> THREAD_STARTERS = Set.of(
            ExecutorService.class.getName(),
            Executors.class.getName(),
            CountDownLatch.class.getName(),
            CyclicBarrier.class.getName(),
            Phaser.class.getName(),
            CompletableFuture.class.getName(),
            LockWaits.class.getName());

    private static final Set<String> THREAD_FACTORY_METHODS = Set.of("ofVirtual", "ofPlatform", "startVirtualThread");
}
