package com.moewadeul.common.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;

import com.moewadeul.common.module.ModuleNames;
import com.moewadeul.outbox.event.domain.OutboxEventHandler;
import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaField;
import com.tngtech.archunit.core.domain.JavaModifier;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import org.springframework.objenesis.SpringObjenesis;

/**
 * 이벤트 이름은 {@code static final String} 상수라 컴파일할 때 값이 박혀서 ArchUnit 의존 그래프에 보이지 않는다.
 * 그래서 두 가지를 따로 본다. 처리기가 받는 이벤트는 {@code eventTypes()} 를 실제로 불러 읽고,
 * 이벤트를 기록하는 쪽은 클래스 파일 상수 풀에서 이벤트 이름 문자열을 찾는다.
 */
final class EventFlowRules {

    private static final String EVENT_CONSTANTS_PACKAGE = "common.event";
    private static final String AGGREGATE_TYPE_SUFFIX = "AGGREGATE_TYPE";
    private static final String EVENTS_CLASS_SUFFIX = "Events";
    private static final int CONSTANT_POOL_UTF8 = 1;

    private EventFlowRules() {}

    static ArchRule eventFlowRule(String rootPackage, Map<String, Map<String, Set<String>>> allowedFlows) {
        return classes()
                .that(DescribedPredicate.describe(
                        "are located under " + rootPackage,
                        javaClass -> javaClass.getPackageName().startsWith(rootPackage + ".")))
                .should(new EventFlowCondition(rootPackage, allowedFlows))
                .as("이벤트는 ALLOWED_EVENT_FLOWS 표에 적힌 모듈이 기록하고 적힌 모듈이 처리한다")
                .allowEmptyShould(true);
    }

    private static final class EventFlowCondition extends ArchCondition<JavaClass> {

        private final String rootPackage;
        private final Map<String, Map<String, Set<String>>> allowedFlows;
        private final List<JavaClass> scanned = new ArrayList<>();

        EventFlowCondition(String rootPackage, Map<String, Map<String, Set<String>>> allowedFlows) {
            super("match the event flow table");
            this.rootPackage = rootPackage;
            this.allowedFlows = allowedFlows;
        }

        @Override
        public void init(Collection<JavaClass> allObjectsToTest) {
            scanned.clear();
            scanned.addAll(allObjectsToTest);
        }

        @Override
        public void check(JavaClass item, ConditionEvents events) {}

        @Override
        public void finish(ConditionEvents events) {
            Map<String, String> producerByEvent = new TreeMap<>();
            Map<String, Set<String>> expectedHandlers = new TreeMap<>();
            allowedFlows.forEach((producer, flows) -> flows.forEach((event, handlers) -> {
                String previous = producerByEvent.put(event, producer);
                if (previous != null) {
                    report(events, "이벤트 " + event + " 이(가) 표에서 생산 모듈 " + previous + " 와 " + producer + " 에 함께 적혀 있다");
                }
                if (handlers.isEmpty()) {
                    report(events, "이벤트 " + event + " 을(를) 구독하는 모듈이 표에 없다. 구독이 없는 이벤트를 기록하면 기록 트랜잭션이 되돌아간다");
                }
                expectedHandlers.computeIfAbsent(event, key -> new TreeSet<>()).addAll(handlers);
            }));

            Map<String, Set<String>> actualHandlers = handlerModulesByEvent(events);
            for (String event : union(actualHandlers.keySet(), expectedHandlers.keySet())) {
                Set<String> actual = actualHandlers.getOrDefault(event, Set.of());
                Set<String> expected = expectedHandlers.getOrDefault(event, Set.of());
                if (!actual.equals(expected)) {
                    report(
                            events,
                            "이벤트 " + event + " 을(를) 처리하는 모듈이 표와 다르다. 표: " + expected + ", 처리기: " + actual
                                    + " (ArchitectureRules.ALLOWED_EVENT_FLOWS 를 고치려면 이슈에 적고 멈춘다)");
                }
            }

            Map<String, Set<String>> referencing = referencingModulesByEvent(producerByEvent.keySet());
            for (String event : producerByEvent.keySet()) {
                Set<String> expected = new TreeSet<>(expectedHandlers.get(event));
                expected.add(producerByEvent.get(event));
                Set<String> actual = referencing.getOrDefault(event, Set.of());
                if (!actual.equals(expected)) {
                    report(
                            events,
                            "이벤트 " + event + " 을(를) 코드에서 쓰는 모듈이 표와 다르다. 표(생산 " + producerByEvent.get(event) + " + 처리): "
                                    + expected + ", 코드: " + actual);
                }
            }

            for (String constant : declaredEventConstants()) {
                if (!producerByEvent.containsKey(constant)) {
                    report(events, "common.event 에 선언된 이벤트 " + constant + " 이(가) ALLOWED_EVENT_FLOWS 표에 없다");
                }
            }
        }

        private Map<String, Set<String>> handlerModulesByEvent(ConditionEvents events) {
            Map<String, Set<String>> modules = new TreeMap<>();
            SpringObjenesis objenesis = new SpringObjenesis();
            for (JavaClass javaClass : scanned) {
                if (javaClass.isInterface()
                        || javaClass.getModifiers().contains(JavaModifier.ABSTRACT)
                        || !javaClass.isAssignableTo(OutboxEventHandler.class)) {
                    continue;
                }
                try {
                    OutboxEventHandler handler = (OutboxEventHandler) objenesis.newInstance(javaClass.reflect());
                    for (String eventType : handler.eventTypes()) {
                        modules.computeIfAbsent(eventType, key -> new TreeSet<>())
                                .add(moduleOf(javaClass));
                    }
                } catch (RuntimeException | LinkageError e) {
                    report(
                            events,
                            "처리기 " + javaClass.getName() + " 의 eventTypes() 를 생성자 없이 읽지 못한다."
                                    + " 이벤트 이름은 필드에 기대지 말고 상수나 정적 표에서 돌려준다: " + e);
                }
            }
            return modules;
        }

        private Map<String, Set<String>> referencingModulesByEvent(Set<String> events) {
            Map<String, Set<String>> modules = new HashMap<>();
            for (JavaClass javaClass : scanned) {
                if (isEventConstantsClass(javaClass)) {
                    continue;
                }
                Set<String> literals = constantPoolStrings(javaClass);
                for (String event : events) {
                    if (literals.contains(event)) {
                        modules.computeIfAbsent(event, key -> new TreeSet<>()).add(moduleOf(javaClass));
                    }
                }
            }
            return modules;
        }

        private Set<String> declaredEventConstants() {
            Set<String> names = new TreeSet<>();
            for (JavaClass javaClass : scanned) {
                if (!isEventConstantsClass(javaClass)
                        || !javaClass.getSimpleName().endsWith(EVENTS_CLASS_SUFFIX)) {
                    continue;
                }
                for (JavaField field : javaClass.getFields()) {
                    boolean stringConstant = field.getModifiers().contains(JavaModifier.PUBLIC)
                            && field.getModifiers().contains(JavaModifier.STATIC)
                            && field.getModifiers().contains(JavaModifier.FINAL)
                            && field.getRawType().isEquivalentTo(String.class)
                            && !field.getName().endsWith(AGGREGATE_TYPE_SUFFIX);
                    if (stringConstant) {
                        names.add(String.valueOf(readStatic(field)));
                    }
                }
            }
            return names;
        }

        private boolean isEventConstantsClass(JavaClass javaClass) {
            String constantsPackage = rootPackage + "." + EVENT_CONSTANTS_PACKAGE;
            return javaClass.getPackageName().equals(constantsPackage);
        }

        private String moduleOf(JavaClass javaClass) {
            return ModuleNames.of(rootPackage, javaClass.getPackageName());
        }

        private static void report(ConditionEvents events, String message) {
            events.add(SimpleConditionEvent.violated(message, message));
        }

        private static Set<String> union(Set<String> first, Set<String> second) {
            Set<String> all = new TreeSet<>(first);
            all.addAll(second);
            return all;
        }
    }

    private static Object readStatic(JavaField field) {
        try {
            return field.reflect().get(null);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(field.getFullName(), e);
        }
    }

    private static Set<String> constantPoolStrings(JavaClass javaClass) {
        Set<String> strings = new HashSet<>();
        try (DataInputStream in = new DataInputStream(javaClass
                .getSource()
                .orElseThrow(() -> new IllegalStateException("클래스 파일 위치를 알 수 없다: " + javaClass.getName()))
                .getUri()
                .toURL()
                .openStream())) {
            in.skipBytes(8);
            int count = in.readUnsignedShort();
            for (int index = 1; index < count; index++) {
                int tag = in.readUnsignedByte();
                switch (tag) {
                    case CONSTANT_POOL_UTF8 -> strings.add(in.readUTF());
                    case 3, 4, 9, 10, 11, 12, 17, 18 -> in.skipBytes(4);
                    case 5, 6 -> {
                        in.skipBytes(8);
                        index++;
                    }
                    case 7, 8, 16, 19, 20 -> in.skipBytes(2);
                    case 15 -> in.skipBytes(3);
                    default -> throw new IllegalStateException("알 수 없는 상수 풀 태그 " + tag + ": " + javaClass.getName());
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return strings;
    }
}
