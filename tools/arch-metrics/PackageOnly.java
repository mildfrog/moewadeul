import com.tngtech.archunit.core.domain.Dependency;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.domain.JavaModifier;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 자기 패키지 안에서만 참조되는 public 최상위 클래스를 낸다.
 * 실행: java -cp <archunit.jar>:<slf4j-api.jar> tools/arch-metrics/PackageOnly.java <main 클래스 폴더> <test 클래스 폴더> [<소스·설정 파일 폴더>...]
 * 한 줄은 `상태 TAB 클래스 이름 TAB 막은 곳`이다.
 * FREE는 운영·테스트 코드와 설정 파일 어디에도 자기 패키지 밖 참조가 없는 것이다.
 * TEST는 운영 코드에는 없고 다른 패키지의 테스트가 참조하는 것이다. STRING은 소스나 설정 파일에 클래스 전체 이름이 있는 것이다. 컴파일 상수만 쓰는 import는 바이트코드에 남지 않아 이 칸으로 잡는다.
 */
public class PackageOnly {
    static final String ROOT = "com.moewadeul.";
    static final Pattern PACKAGE = Pattern.compile("^package ([\\w.]+);", Pattern.MULTILINE);

    static JavaClass top(JavaClass c) {
        while (c.getEnclosingClass().isPresent()) {
            c = c.getEnclosingClass().get();
        }
        return c;
    }

    static boolean isTest(JavaClass c, String testDir) {
        return c.getSource().map(s -> s.getUri().toString().contains(testDir)).orElse(false);
    }

    public static void main(String[] args) throws IOException {
        String testDir = Path.of(args[1]).toAbsolutePath().normalize().toUri().getPath();
        JavaClasses all = new ClassFileImporter().importPaths(Path.of(args[0]), Path.of(args[1]));
        List<String[]> resourceTexts = new ArrayList<>();
        for (int i = 2; i < args.length; i++) {
            try (Stream<Path> files = Files.walk(Path.of(args[i]))) {
                for (Path p : files.filter(Files::isRegularFile).toList()) {
                    String n = p.toString();
                    if (n.endsWith(".java") || n.endsWith(".xml") || n.endsWith(".yml") || n.endsWith(".yaml") || n.endsWith(".properties")
                            || n.endsWith(".factories") || n.endsWith(".imports")) {
                        String text = Files.readString(p);
                        String pkg = "";
                        if (n.endsWith(".java")) {
                            Matcher m = PACKAGE.matcher(text);
                            pkg = m.find() ? m.group(1) : "";
                        }
                        resourceTexts.add(new String[] {pkg, text});
                    }
                }
            }
        }

        TreeMap<String, String> result = new TreeMap<>();
        int total = 0;
        int moduleTotal = 0;
        for (JavaClass c : all) {
            if (isTest(c, testDir) || c.getEnclosingClass().isPresent() || !c.getModifiers().contains(JavaModifier.PUBLIC)
                    || !c.getPackageName().startsWith(ROOT) || c.getSimpleName().equals("package-info")) {
                continue;
            }
            total++;
            if (!c.getPackageName().startsWith(ROOT + "common")) {
                moduleTotal++;
            }
            Set<String> mainUsers = new TreeSet<>();
            Set<String> testUsers = new TreeSet<>();
            Set<String> ownUsers = new TreeSet<>();
            for (JavaClass member : all) {
                if (!top(member).getName().equals(c.getName())) {
                    continue;
                }
                for (Dependency d : member.getDirectDependenciesToSelf()) {
                    JavaClass from = top(d.getOriginClass());
                    if (from.getPackageName().equals(c.getPackageName())) {
                        if (!from.getName().equals(c.getName()) && !isTest(from, testDir)) {
                            ownUsers.add(from.getName());
                        }
                        continue;
                    }
                    (isTest(from, testDir) ? testUsers : mainUsers).add(from.getName());
                }
            }
            if (!mainUsers.isEmpty()) {
                continue;
            }
            String name = c.getName();
            Pattern named = Pattern.compile(Pattern.quote(name.replace('$', '.')) + "(?![\\w$])");
            if (!testUsers.isEmpty()) {
                result.put(name, "TEST\t" + name + "\t" + testUsers.stream().limit(3).collect(Collectors.joining(", ")));
            } else if (resourceTexts.stream()
                    .anyMatch(t -> !t[0].equals(c.getPackageName()) && named.matcher(t[1]).find())) {
                result.put(name, "STRING\t" + name + "\t이름이 문자열이나 import로만 있음");
            } else {
                result.put(name, "FREE\t" + name + "\t" + (ownUsers.isEmpty() ? "참조없음" : ""));
            }
        }
        System.out.println("# public 최상위 클래스 " + total + "개(common 제외 " + moduleTotal + "개), 운영 코드에서 자기 패키지 밖 참조 없음 " + result.size() + "개");
        result.values().forEach(System.out::println);
    }
}
