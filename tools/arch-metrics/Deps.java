import com.tngtech.archunit.core.domain.Dependency;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * 컴파일된 운영 클래스의 의존 그래프를 낸다.
 * 실행: java -cp <archunit.jar>:<slf4j-api.jar> tools/arch-metrics/Deps.java backend/build/classes/java/main
 * 단위는 최상위 패키지(모듈)와 common.<하위 패키지>다. 의존 수는 클래스 사이 의존 하나를 1로 센다.
 */
public class Deps {
    static final String ROOT = "com.moewadeul.";

    static String unit(JavaClass c) {
        String p = c.getPackageName();
        if (!p.startsWith(ROOT)) {
            return null;
        }
        String[] s = p.substring(ROOT.length()).split("\\.");
        if (s[0].equals("common")) {
            return s.length > 1 ? "common." + s[1] : "common";
        }
        return s[0];
    }

    static String layer(JavaClass c) {
        String[] s = c.getPackageName().substring(ROOT.length()).split("\\.");
        return s.length > 2 ? s[2] : "";
    }

    public static void main(String[] args) {
        JavaClasses classes =
                new ClassFileImporter().withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS).importPath(args[0]);

        Map<String, Map<String, Integer>> units = new TreeMap<>();
        Map<String, Map<String, Map<String, Integer>>> layers = new TreeMap<>();
        for (JavaClass c : classes) {
            String from = unit(c);
            if (from == null) {
                continue;
            }
            for (Dependency d : c.getDirectDependenciesFromSelf()) {
                JavaClass target = d.getTargetClass();
                String to = unit(target);
                if (to == null) {
                    continue;
                }
                if (!to.equals(from)) {
                    units.computeIfAbsent(from, k -> new TreeMap<>()).merge(to, 1, Integer::sum);
                } else if (!from.startsWith("common")) {
                    String a = layer(c);
                    String b = layer(target);
                    if (!a.isEmpty() && !b.isEmpty() && !a.equals(b)) {
                        layers.computeIfAbsent(from, k -> new TreeMap<>())
                                .computeIfAbsent(a, k -> new TreeMap<>())
                                .merge(b, 1, Integer::sum);
                    }
                }
            }
        }

        int edges = units.values().stream().mapToInt(Map::size).sum();
        System.out.println("== 단위 사이 의존 (단위 " + allNodes(units).size() + "개, 간선 " + edges + "개)");
        units.forEach((from, targets) -> System.out.println("  " + from + " -> " + targets));

        System.out.println("== 단위 사이 순환 (Tarjan, 크기 2 이상)");
        printCycles(units);

        System.out.println("== 모듈 안 계층 순환 (presentation/application/domain/infrastructure)");
        layers.forEach((module, graph) -> {
            List<List<String>> cycles = cycles(graph);
            if (!cycles.isEmpty()) {
                System.out.println("  " + module + ": " + cycles + "  " + graph);
            }
        });
        if (layers.values().stream().allMatch(g -> cycles(g).isEmpty())) {
            System.out.println("  없음");
        }
    }

    static void printCycles(Map<String, Map<String, Integer>> graph) {
        List<List<String>> cycles = cycles(graph);
        if (cycles.isEmpty()) {
            System.out.println("  없음");
        }
        for (List<String> c : cycles) {
            System.out.println("  " + c);
        }
    }

    static Set<String> allNodes(Map<String, Map<String, Integer>> graph) {
        Set<String> nodes = new TreeSet<>(graph.keySet());
        graph.values().forEach(m -> nodes.addAll(m.keySet()));
        return nodes;
    }

    static List<List<String>> cycles(Map<String, Map<String, Integer>> graph) {
        Map<String, Integer> index = new HashMap<>();
        Map<String, Integer> low = new HashMap<>();
        Deque<String> stack = new ArrayDeque<>();
        Set<String> onStack = new HashSet<>();
        List<List<String>> out = new ArrayList<>();
        int[] counter = {0};
        for (String n : allNodes(graph)) {
            if (!index.containsKey(n)) {
                visit(n, graph, index, low, stack, onStack, out, counter);
            }
        }
        out.removeIf(c -> c.size() < 2);
        out.forEach(c -> c.sort(null));
        return out;
    }

    static void visit(String v, Map<String, Map<String, Integer>> graph, Map<String, Integer> index,
            Map<String, Integer> low, Deque<String> stack, Set<String> onStack, List<List<String>> out, int[] counter) {
        index.put(v, counter[0]);
        low.put(v, counter[0]);
        counter[0]++;
        stack.push(v);
        onStack.add(v);
        for (String w : graph.getOrDefault(v, Map.of()).keySet()) {
            if (!index.containsKey(w)) {
                visit(w, graph, index, low, stack, onStack, out, counter);
                low.put(v, Math.min(low.get(v), low.get(w)));
            } else if (onStack.contains(w)) {
                low.put(v, Math.min(low.get(v), index.get(w)));
            }
        }
        if (low.get(v).equals(index.get(v))) {
            List<String> component = new ArrayList<>();
            String w;
            do {
                w = stack.pop();
                onStack.remove(w);
                component.add(w);
            } while (!w.equals(v));
            out.add(component);
        }
    }
}
