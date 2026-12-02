package com.moewadeul.common.architecture;

import com.tngtech.archunit.core.domain.Dependency;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Function;

/** 클래스 하나씩 보는 ArchCondition 으로는 순환을 볼 수 없어서, init 에서 비우고 check 에서 의존을 모은 뒤 finish 에서 기능 그래프의 강연결 요소를 찾는다. */
final class FeatureCycles {

    private FeatureCycles() {}

    static ArchCondition<JavaClass> notFormCycles(
            Function<JavaClass, Optional<String>> featureOf, Map<Set<String>, String> knownCycles) {
        return new ArchCondition<>("not depend on features of the same module in a cycle") {
            private final Map<String, Map<String, Dependency>> edges = new TreeMap<>();

            @Override
            public void init(Collection<JavaClass> allObjectsToTest) {
                edges.clear();
            }

            @Override
            public void check(JavaClass item, ConditionEvents events) {
                Optional<String> source = featureOf.apply(item);
                if (source.isEmpty()) {
                    return;
                }
                for (Dependency dependency : item.getDirectDependenciesFromSelf()) {
                    featureOf
                            .apply(dependency.getTargetClass())
                            .filter(target -> !target.equals(source.get()))
                            .filter(target -> moduleOf(target).equals(moduleOf(source.get())))
                            .ifPresent(target -> edges.computeIfAbsent(source.get(), k -> new TreeMap<>())
                                    .putIfAbsent(target, dependency));
                }
            }

            @Override
            public void finish(ConditionEvents events) {
                Set<Set<String>> unmatched = new HashSet<>(knownCycles.keySet());
                for (Set<String> cycle : stronglyConnected(edges)) {
                    if (unmatched.remove(cycle)) {
                        continue;
                    }
                    events.add(SimpleConditionEvent.violated(cycle, describe(cycle)));
                }
                for (Set<String> stale : unmatched) {
                    events.add(SimpleConditionEvent.violated(
                            stale,
                            "KNOWN_FEATURE_CYCLES 의 순환 " + new TreeSet<>(stale)
                                    + " 이(가) 지금 순환과 맞지 않는다. 순환이 줄었으면 표를 고친다"));
                }
            }

            private String describe(Set<String> cycle) {
                StringBuilder message = new StringBuilder("기능 " + new TreeSet<>(cycle) + " 이(가) 순환해서 의존한다:");
                for (String source : new TreeSet<>(cycle)) {
                    edges.getOrDefault(source, Map.of()).forEach((target, dependency) -> {
                        if (cycle.contains(target)) {
                            message.append(System.lineSeparator())
                                    .append("  ")
                                    .append(source)
                                    .append(" -> ")
                                    .append(target)
                                    .append(": ")
                                    .append(dependency.getDescription());
                        }
                    });
                }
                return message.toString();
            }
        };
    }

    private static String moduleOf(String feature) {
        return feature.substring(0, feature.indexOf('.'));
    }

    private static List<Set<String>> stronglyConnected(Map<String, Map<String, Dependency>> edges) {
        Set<String> nodes = new TreeSet<>(edges.keySet());
        edges.values().forEach(targets -> nodes.addAll(targets.keySet()));
        Map<String, Integer> index = new HashMap<>();
        Map<String, Integer> low = new HashMap<>();
        Deque<String> stack = new ArrayDeque<>();
        Set<String> onStack = new HashSet<>();
        List<Set<String>> components = new ArrayList<>();
        for (String node : nodes) {
            if (!index.containsKey(node)) {
                visit(node, edges, index, low, stack, onStack, components);
            }
        }
        return components;
    }

    private static void visit(
            String node,
            Map<String, Map<String, Dependency>> edges,
            Map<String, Integer> index,
            Map<String, Integer> low,
            Deque<String> stack,
            Set<String> onStack,
            List<Set<String>> components) {
        index.put(node, index.size());
        low.put(node, index.get(node));
        stack.push(node);
        onStack.add(node);
        for (String next : edges.getOrDefault(node, new LinkedHashMap<>()).keySet()) {
            if (!index.containsKey(next)) {
                visit(next, edges, index, low, stack, onStack, components);
                low.put(node, Math.min(low.get(node), low.get(next)));
            } else if (onStack.contains(next)) {
                low.put(node, Math.min(low.get(node), index.get(next)));
            }
        }
        if (low.get(node).equals(index.get(node))) {
            Set<String> component = new TreeSet<>();
            String member;
            do {
                member = stack.pop();
                onStack.remove(member);
                component.add(member);
            } while (!member.equals(node));
            if (component.size() > 1) {
                components.add(Set.copyOf(component));
            }
        }
    }
}
