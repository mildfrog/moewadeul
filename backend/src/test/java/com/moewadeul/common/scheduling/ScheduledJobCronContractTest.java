package com.moewadeul.common.scheduling;

import static org.assertj.core.api.Assertions.assertThat;

import archfixture.scheduling.CronProbe;
import com.moewadeul.common.time.KoreaTime;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.stereotype.Component;

class ScheduledJobCronContractTest {

    private static final String DAILY = "daily";
    private static final Map<String, String> FIXED_EXPRESSIONS = Map.of(
            "moewadeul.basecamp.auto-transition.cron", "0 0/10 0 * * *",
            "moewadeul.program.payment-expiry.cron", "0 * * * * *",
            "moewadeul.trust.sanction-expiry.cron", "0 */10 * * * *");
    private static final Pattern PLACEHOLDER = Pattern.compile("\\$\\{([^:}]+):([^}]+)}");
    private static final ZonedDateTime FROM =
            LocalDateTime.of(2026, 11, 5, 23, 59, 59).atZone(ZoneId.of(KoreaTime.ZONE_ID));

    record CronCheck(Map<String, String> schedules, List<String> problems) {}

    @Test
    @DisplayName(
            "@Scheduled 크론 작업은 ${속성:기본 표현식} 형식에 정해 둔 목록과 같고, 기본 표현식이 유효하고 한국 시간으로 돌며, 자주 도는 작업은 정해 둔 표현식을, 하루 한 번 도는 작업은 주기를 지킨다")
    void cronJobsRunAtExpectedKoreanTimeAndInterval() throws ClassNotFoundException {
        CronCheck result = check(scheduledCronMethods());

        assertThat(result.problems()).isEmpty();
        assertThat(result.schedules())
                .containsOnly(
                        Map.entry("moewadeul.aisearch.usage-cleanup.cron", DAILY),
                        Map.entry("moewadeul.basecamp.auto-transition.cron", "00:00 PT10M"),
                        Map.entry("moewadeul.basecamp.contact-cleanup.cron", DAILY),
                        Map.entry("moewadeul.idempotency.cleanup.cron", DAILY),
                        Map.entry("moewadeul.member.email-verification-cleanup.cron", DAILY),
                        Map.entry("moewadeul.member.login-history-cleanup.cron", DAILY),
                        Map.entry("moewadeul.member.reset-throttle-cleanup.cron", DAILY),
                        Map.entry("moewadeul.member.reset-token-cleanup.cron", DAILY),
                        Map.entry("moewadeul.member.unverified-cleanup.cron", DAILY),
                        Map.entry("moewadeul.moderation.report-content-cleanup.cron", DAILY),
                        Map.entry("moewadeul.notification.cleanup.cron", DAILY),
                        Map.entry("moewadeul.outbox.cleanup.cron", DAILY),
                        Map.entry("moewadeul.program.payment-expiry.cron", "00:00 PT1M"),
                        Map.entry("moewadeul.publicdata.gocamping.sync.cron", DAILY),
                        Map.entry("moewadeul.trust.ci-retention-cleanup.cron", DAILY),
                        Map.entry("moewadeul.trust.report-content-cleanup.cron", DAILY),
                        Map.entry("moewadeul.trust.sanction-expiry.cron", "00:00 PT10M"));
    }

    @Test
    @DisplayName(
            "자리표시자 없는 cron, 한국 시간이 아닌 작업, 정해 둔 표현식과 다른 값, 유효하지 않거나 주기가 일정하지 않은 표현식을 찾고, @Schedules 묶음과 하루가 아닌 주기도 읽는다")
    void cronProblemsAreFound() {
        CronCheck result = check(cronsOf(CronProbe.class));

        assertThat(result.problems())
                .containsExactlyInAnyOrder(
                        "형식이 ${속성:기본 표현식}이 아니다: 0 0 4 * * *",
                        "한국 시간으로 돌지 않는다: ${probe.utc.cron:0 0 4 * * *}",
                        "정해 둔 표현식과 다르다: moewadeul.program.payment-expiry.cron = 0 */5 * * * *",
                        "기본 표현식이 유효하지 않다: 0 0 25 * * *",
                        "주기가 일정하지 않다: 0 0 1,5 * * *");
        assertThat(result.schedules())
                .containsEntry("probe.first.cron", DAILY)
                .containsEntry("probe.second.cron", DAILY)
                .containsEntry("probe.weekly.cron", "03:00 PT168H");
    }

    static CronCheck check(List<Scheduled> crons) {
        Map<String, String> schedules = new TreeMap<>();
        List<String> problems = new ArrayList<>();
        for (Scheduled scheduled : crons) {
            Matcher placeholder = PLACEHOLDER.matcher(scheduled.cron());
            if (!placeholder.matches()) {
                problems.add("형식이 ${속성:기본 표현식}이 아니다: " + scheduled.cron());
                continue;
            }
            if (!scheduled.zone().equals(KoreaTime.ZONE_ID)) {
                problems.add("한국 시간으로 돌지 않는다: " + scheduled.cron());
            }
            String property = placeholder.group(1);
            String expression = placeholder.group(2);
            if (FIXED_EXPRESSIONS.containsKey(property)
                    && !FIXED_EXPRESSIONS.get(property).equals(expression)) {
                problems.add("정해 둔 표현식과 다르다: " + property + " = " + expression);
            }
            if (!CronExpression.isValidExpression(expression)) {
                problems.add("기본 표현식이 유효하지 않다: " + expression);
                continue;
            }
            CronExpression cron = CronExpression.parse(expression);
            ZonedDateTime first = cron.next(FROM);
            ZonedDateTime second = cron.next(first);
            ZonedDateTime third = cron.next(second);
            Duration gap = Duration.between(first, second);
            if (!Duration.between(second, third).equals(gap)) {
                problems.add("주기가 일정하지 않다: " + expression);
                continue;
            }
            schedules.merge(
                    property, gap.equals(Duration.ofDays(1)) ? DAILY : first.toLocalTime() + " " + gap, (a, b) -> a);
        }
        return new CronCheck(schedules, problems);
    }

    private static List<Scheduled> scheduledCronMethods() throws ClassNotFoundException {
        ClassPathScanningCandidateComponentProvider scanner = new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AnnotationTypeFilter(Component.class));
        List<Scheduled> found = new ArrayList<>();
        for (BeanDefinition definition : scanner.findCandidateComponents("com.moewadeul")) {
            found.addAll(cronsOf(Class.forName(definition.getBeanClassName())));
        }
        return found;
    }

    private static List<Scheduled> cronsOf(Class<?> type) {
        return Arrays.stream(type.getDeclaredMethods())
                .flatMap(method ->
                        AnnotatedElementUtils.getMergedRepeatableAnnotations(method, Scheduled.class).stream())
                .filter(scheduled -> !scheduled.cron().isEmpty())
                .toList();
    }
}
