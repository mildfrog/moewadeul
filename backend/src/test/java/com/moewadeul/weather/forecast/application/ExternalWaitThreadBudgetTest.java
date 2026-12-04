package com.moewadeul.weather.forecast.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.domain.JavaModifier;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.core.env.MutablePropertySources;
import org.springframework.core.env.PropertyResolver;
import org.springframework.core.env.PropertySourcesPropertyResolver;
import org.springframework.core.io.ClassPathResource;
import org.springframework.resilience.annotation.ConcurrencyLimit;
import org.springframework.util.ReflectionUtils;

class ExternalWaitThreadBudgetTest {

    private static final int DB_ONLY_REQUEST_THREADS = 10;

    @Test
    @DisplayName("동시 호출 한도를 둔 외부 API의 대기 스레드와 날씨 캐시 대기 수를 모두 더해도 운영 Tomcat 스레드에 DB만 쓰는 요청의 몫이 남는다")
    void externalWaitsLeaveRoomForDbOnlyRequests() throws IOException {
        PropertyResolver prod = prodProperties();
        List<ConcurrencyLimit> limits = limitsIn(new ClassFileImporter()
                .withImportOption(new ImportOption.DoNotIncludeTests())
                .importPackages("com.moewadeul"));
        int externalWaits = WeatherCaches.MAX_WAITERS
                + limits.stream()
                        .mapToInt(limit -> Integer.parseInt(prod.resolveRequiredPlaceholders(limit.limitString())))
                        .sum();
        int tomcatThreads = prod.getRequiredProperty("server.tomcat.threads.max", Integer.class);

        assertThat(limits).isNotEmpty();
        assertThat(tomcatThreads - externalWaits)
                .as(
                        "외부 대기 %d개에 DB만 쓰는 요청 몫 %d개를 더한 만큼 application-prod.yml의 server.tomcat.threads.max를 올린다",
                        externalWaits, DB_ONLY_REQUEST_THREADS)
                .isGreaterThanOrEqualTo(DB_ONLY_REQUEST_THREADS);
    }

    @Test
    @DisplayName("클래스에 단 한도는 한 번, 메서드에 단 한도는 클래스 한도가 있어도 따로 세고, 상위 클래스·합성 애너테이션으로 단 한도도 세되 추상 클래스와 애너테이션 선언 자체는 세지 않는다")
    void limitsAreCollectedLikeSpring() {
        assertThat(limitsIn(new ClassFileImporter().importPackages("archfixture.concurrencylimit")))
                .extracting(ConcurrencyLimit::limitString)
                .containsExactlyInAnyOrder("3", "9", "2", "5", "4", "6");
    }

    static List<ConcurrencyLimit> limitsIn(JavaClasses classes) {
        return classes.stream()
                .filter(javaClass ->
                        !javaClass.isInterface() && !javaClass.getModifiers().contains(JavaModifier.ABSTRACT))
                .map(JavaClass::reflect)
                .flatMap(ExternalWaitThreadBudgetTest::concurrencyLimits)
                .toList();
    }

    // Spring은 메서드에 단 한도마다 따로 제한하고, 클래스에 단 한도는 자기 한도가 없는 메서드끼리 함께 쓴다.
    private static Stream<ConcurrencyLimit> concurrencyLimits(Class<?> type) {
        Stream<ConcurrencyLimit> shared =
                Stream.ofNullable(AnnotatedElementUtils.findMergedAnnotation(type, ConcurrencyLimit.class));
        Stream<ConcurrencyLimit> perMethod = Arrays.stream(ReflectionUtils.getUniqueDeclaredMethods(type))
                .map(method -> AnnotatedElementUtils.findMergedAnnotation(method, ConcurrencyLimit.class))
                .filter(Objects::nonNull);
        return Stream.concat(shared, perMethod);
    }

    private static PropertyResolver prodProperties() throws IOException {
        var loader = new YamlPropertySourceLoader();
        MutablePropertySources sources = new MutablePropertySources();
        loader.load("prod", new ClassPathResource("application-prod.yml")).forEach(sources::addLast);
        loader.load("base", new ClassPathResource("application.yml")).forEach(sources::addLast);
        return new PropertySourcesPropertyResolver(sources);
    }
}
