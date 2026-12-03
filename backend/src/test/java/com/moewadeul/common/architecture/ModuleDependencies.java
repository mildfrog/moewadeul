package com.moewadeul.common.architecture;

import com.moewadeul.MoewadeulApplication;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;
import org.springframework.modulith.ApplicationModule;
import org.springframework.modulith.core.ApplicationModules;

/** 모듈 루트 package-info 의 {@code @ApplicationModule(allowedDependencies)} 를 모듈 → 허용 대상 모듈 표로 읽는다. */
final class ModuleDependencies {

    private ModuleDependencies() {}

    static ApplicationModules application() {
        return ApplicationModules.of(MoewadeulApplication.class);
    }

    static Map<String, Set<String>> allowed() {
        return allowed(application());
    }

    static Map<String, Set<String>> allowed(ApplicationModules modules) {
        Map<String, Set<String>> allowed = new TreeMap<>();
        modules.forEach(module -> allowed.put(
                module.getIdentifier().toString(),
                module.getAllowedDependencies(modules).stream()
                        .map(dependency ->
                                dependency.getTargetModule().getIdentifier().toString())
                        .collect(Collectors.toCollection(TreeSet::new))));
        return allowed;
    }

    /** 선언이 없으면 Modulith 는 모든 의존을 허용하므로, 선언 없는 모듈을 찾아 닫힌 목록을 강제한다. */
    static List<String> undeclared(ApplicationModules modules) {
        return modules.stream()
                .filter(module -> module.getBasePackage()
                        .getAnnotation(ApplicationModule.class)
                        .map(annotation ->
                                List.of(annotation.allowedDependencies()).contains(ApplicationModule.OPEN_TOKEN))
                        .orElse(true))
                .map(module -> module.getIdentifier().toString())
                .sorted()
                .toList();
    }

    static List<String> open(ApplicationModules modules) {
        return modules.stream()
                .filter(module -> module.getBasePackage()
                        .getAnnotation(ApplicationModule.class)
                        .map(annotation -> annotation.type() == ApplicationModule.Type.OPEN)
                        .orElse(false))
                .map(module -> module.getIdentifier().toString())
                .sorted()
                .toList();
    }

    /** Modulith 는 코드 의존의 순환만 막는다. 표 읽기와 외래 키도 이 선언을 따르므로 선언 자체의 순환도 막는다. */
    static Optional<String> cycle(Map<String, Set<String>> allowed) {
        Map<String, Integer> state = new HashMap<>();
        for (String module : allowed.keySet()) {
            Optional<String> cycle = findCycle(module, allowed, state, new ArrayDeque<>());
            if (cycle.isPresent()) {
                return cycle;
            }
        }
        return Optional.empty();
    }

    private static Optional<String> findCycle(
            String module, Map<String, Set<String>> allowed, Map<String, Integer> state, Deque<String> path) {
        if (state.getOrDefault(module, 0) == 2) {
            return Optional.empty();
        }
        if (state.getOrDefault(module, 0) == 1) {
            return Optional.of(path + " -> " + module);
        }
        state.put(module, 1);
        path.addLast(module);
        for (String next : allowed.getOrDefault(module, Set.of())) {
            Optional<String> cycle = findCycle(next, allowed, state, path);
            if (cycle.isPresent()) {
                return cycle;
            }
        }
        path.removeLast();
        state.put(module, 2);
        return Optional.empty();
    }
}
