# arch-metrics

구조를 바꾸는 이슈(#1106~#1116)가 전후를 같은 숫자로 비교하도록, 2026-11-30 진단에 쓴 측정 도구를 저장소에 남긴다. `c_layout_move.py`와 `make_package_private.py`를 빼면 도구는 읽기만 하고, 백엔드 소스와 Gradle 빌드는 건드리지 않는다. Python은 표준 라이브러리만 쓴다.

## 도구

| 파일 | 재는 것 |
|---|---|
| `test_times.py` | Gradle 테스트 결과 XML에서 클래스별 실행 시간, 테스트 수, Spring 컨텍스트 기동 횟수 |
| `cochange.py` | git 이력에서 모듈이 함께 바뀐 횟수와 조건부 비율 |
| `Deps.java` | 컴파일된 클래스의 모듈·`common.<하위 패키지>` 의존 그래프, 순환, 모듈 안 계층 순환 |
| `PackageOnly.java` | 자기 패키지 안에서만 참조되는 public 최상위 클래스 |
| `make_package_private.py` | `PackageOnly.java`가 낸 FREE 줄을 받아 그 클래스의 최상위 `public`을 지운다. 소스를 바꾼다 |
| `public_count.py` | 패키지 아래 최상위 클래스 수와 그중 public 수 |
| `c_layout_move.py` | 모듈을 기능 패키지 배치(C)로 옮긴다. 읽기만 하는 다른 도구와 달리 소스를 바꾼다 |
| `size.py` | 테스트 Java 줄 수, private 픽스처 메서드 수, 손으로 쓴 API 타입 줄 수 |
| `test_counts.py` | 테스트 파일별 `@Test` 수와 `assertThat` 수를 두 리비전에서 비교 |

### test_times.py

```
cd backend && ./gradlew check
python3 tools/arch-metrics/test_times.py backend/build/test-results
```

CI에서는 `test-reports` 아티팩트를 풀어 그 폴더를 넘긴다. 하위 폴더 이름(`test`, `integrationTest`)이 태스크 이름이 된다. `--top N`은 느린 클래스 수, `--json 파일`은 클래스별 원자료를 저장한다. 단위 테스트의 컨텍스트 기동(38회)은 `@WebMvcTest` 슬라이스라서 통합 테스트의 21회와 따로 센다.

### cochange.py

```
python3 tools/arch-metrics/cochange.py
python3 tools/arch-metrics/cochange.py --pair community memory
```

- 단위는 최상위 패키지(모듈)와 `common.<하위 패키지>`다. 운영 Java와 `resources/mapper` 경로만 센다. 옛 패키지 `pitchmap` 경로도 같은 모듈로 센다.
- 머지 커밋을 빼고, 단위 8개 이상을 건드린 커밋은 대량 변경이라 뺀다(`--max-units`).
- 인자가 없으면 모든 커밋의 표와, 제목이 `fix`·`feat`·`perf`로 시작하는 커밋만의 표를 낸다. `--types`로 바꾼다.
- `--pair A B`는 그 쌍의 `P(B|A)`와 `P(A|B)`를 전체, `--split` 날짜 전, 그 이후로 나눠 보여 준다. 기본 날짜는 `common.moderation`·`common.image`로 공통 코드를 모은 2026-10-30이다.
- `--rev`로 다른 리비전을, `--repo`로 다른 저장소를 잰다.

### Deps.java

단일 파일 Java 프로그램이다. ArchUnit 1.5.1을 `backend/build.gradle.kts`의 `testImplementation`에서 쓰고 있어서 Gradle 캐시에서 jar를 가져온다.

```
cd backend && ./gradlew compileJava
A=$(find ~/.gradle/caches/modules-2 -name 'archunit-1.5.1.jar' | head -1)
S=$(find ~/.gradle/caches/modules-2 -name 'slf4j-api-2*.jar' | head -1)
java -cp "$A:$S" tools/arch-metrics/Deps.java backend/build/classes/java/main
```

`SLF4J(W)` 경고 세 줄은 로깅 구현이 없어서 나오며 결과와 무관하다. 의존 수는 클래스 사이 의존 하나를 1로 센다. 순환은 크기 2 이상인 강연결 요소(Tarjan)만 낸다. 모듈 안 계층 순환은 `<모듈>.<기능>.<계층>`의 계층(`presentation`·`application`·`domain`·`infrastructure`)을 노드로 본다. 순환이 없으면 `없음`을 찍는다.

### PackageOnly.java

운영 코드에서 자기 패키지 밖의 참조가 없는 public 최상위 클래스를 낸다. 클래스 사이 의존은 Deps.java와 같은 ArchUnit으로 읽고, 중첩 클래스를 향한 의존은 바깥 클래스의 의존으로 센다.

```
cd backend && ./gradlew compileJava compileTestJava
A=$(find ~/.gradle/caches/modules-2 -name 'archunit-1.5.1.jar' | head -1)
S=$(find ~/.gradle/caches/modules-2 -name 'slf4j-api-2*.jar' | head -1)
java -cp "$A:$S" tools/arch-metrics/PackageOnly.java backend/build/classes/java/main backend/build/classes/java/test backend/src/main/java backend/src/test/java backend/src/main/resources backend/src/test/resources
```

첫 줄에 public 최상위 클래스 수(`common` 제외 수 포함)와 후보 수가 나온다. 이어지는 줄은 `상태 TAB 클래스 TAB 막은 곳`이다.

- `FREE`는 테스트와 설정 파일에도 자기 패키지 밖 참조가 없어 바로 package-private으로 바꿀 수 있다. 막은 곳 칸의 `참조없음`은 자기 패키지에서도 참조가 없다는 뜻이고, 스프링이 만드는 빈이 대부분이다.
- `TEST`는 다른 패키지의 테스트가 참조한다. 바꾸려면 그 테스트를 옮겨야 한다.
- `STRING`은 소스나 설정 파일에 클래스 전체 이름이 있다. 컴파일 상수(`static final`)만 쓰는 import는 바이트코드에 남지 않아 여기로 잡힌다.

바꾼 뒤에는 `./gradlew compileJava compileTestJava`로 확인한다. 2026-11-30(38d1e0fa) 전에는 테스트가 빈의 `getClass().getInterfaces()`로 JDK 프록시를 감싸는 경우가 있어 `./gradlew concurrencyTest`도 함께 돌려야 했다. 지금은 `TestCodeConventionTest`가 그 호출을 막는다.

### public_count.py

```
python3 tools/arch-metrics/public_count.py content
python3 tools/arch-metrics/public_count.py --rev origin/develop community memory review common/image
```

패키지는 `backend/src/main/java/com/moewadeul` 아래 경로다. `--rev`를 주면 그 리비전의 파일을 git에서 읽어 옮기기 전 수를 같은 방법으로 잰다. 모듈을 기능 패키지 배치(C)로 옮긴 뒤 접근 범위가 좁아졌는지 볼 때 쓴다. 자기 패키지 밖에서 쓰이지 않는 public 클래스는 `PackageOnly.java`로 본다.

### c_layout_move.py

```
python3 tools/arch-metrics/c_layout_move.py tools/arch-metrics/c_layout/<이슈>.map 패키지...
```

배치 표(`c_layout/*.map`)가 클래스마다 옮겨 갈 기능 패키지를 정한다. 형식은 파일 머리의 설명에 있다. 넘긴 패키지 아래 운영·테스트 Java 파일이 표나 `keep`에 하나라도 빠지면 아무것도 바꾸지 않고 멈춘다. `git mv`와 package 줄, import, 매퍼 XML의 전체 이름과 위치를 함께 바꾼다. 그 뒤 `./gradlew spotlessApply`를 돌리고, 다른 모듈이 쓰는 클래스에 `@NamedInterface(name = "api", propagate = false)`를 단다. #1110 때는 `PackageOnly.java`와 `make_package_private.py`로 package-private 전환도 했지만, 그 공개 범위 규칙은 2026-12-04(PR #1187)에 지웠다.

`c_layout/1110-content.map`은 #1110의 이동이다. `e553a5509e~1`에서 아래 명령을 돌리면 #1139가 쓴 일회용 스크립트와 같은 결과(스테이징한 `git diff -M`이 바이트 단위로 같다)가 나온다.

```
python3 tools/arch-metrics/c_layout_move.py tools/arch-metrics/c_layout/1110-content.map community memory review common/image common/moderation
```

### size.py

```
python3 tools/arch-metrics/size.py
```

세는 방법은 파일 머리의 설명과 같다. 날 SQL `INSERT`(221번, 95개 파일)도 함께 낸다.

### test_counts.py

```
python3 tools/arch-metrics/test_counts.py --base origin/develop
```

테스트 픽스처를 정리하는 PR이 검증 줄을 건드리지 않았는지 본다. `@Test`·`@ParameterizedTest`·`@RepeatedTest`·`@TestFactory` 수와 `assertThat(` 수를 파일마다 세고, 주석은 뺀다. 두 리비전(`--base`, `--head`, 기본 `HEAD`)의 값이 다른 파일이 있으면 파일 이름과 함께 출력하고 종료 코드 1로 끝난다.

## 2026-11-30 기준선

| 지표 | 값 | 잰 대상 |
|---|---|---|
| CI `check` | 12.3분(`./gradlew check` 12.25분) | CI 실행 46219855060 |
| CI `check` 작업 전체 | 13.1분 | 같은 실행 |
| 통합 테스트 | 263클래스, 2,806개, 클래스 시간 합 10.6분 | 같은 실행 |
| 통합 테스트 컨텍스트 기동 | 21회, 193초 | 같은 실행 |
| 10초 넘는 통합 테스트 클래스 | 12개, 합 3.9분 | 같은 실행 |
| 단위 테스트 | 2,224개, 0.8분 | 같은 실행 |
| 테스트 Java 줄 수 | 102,073줄(10.2만) | `9ac5283a` |
| private 픽스처 메서드 | 189개 | `9ac5283a` |
| 손으로 쓴 API 타입 | 1,267줄(17개 파일) | `9ac5283a` |
| P(memory\|community) | 63%(12/19), 2026-10-30 이후 | `9ac5283a` |

CI 실행 46219855060의 head 커밋이 `9ac5283a`(PR #1102 머지, develop)이고, 코드 지표도 이 커밋에서 다시 쟀다. CI 숫자는 그 실행의 테스트 결과를 `python3 tools/arch-metrics/test_times.py <test-results 폴더>`에 넣으면 같게 나온다.

기준선에는 같이 적어 둘 값이 몇 가지 있다.

- P(memory|community)의 전체 기간 값은 54%(34/63)이고, 10-30 이전은 50%(22/44)다. 63%는 10-30 이후 19개 커밋 중 12개다. 거꾸로 P(community|memory)는 67%(34/51)로 기간에 따라 거의 변하지 않는다.
- `fix`·`feat`·`perf` 커밋만 보면 P(memory|community)는 전체 33%(12/36), 10-30 이후 46%(6/13)다. 진단 때는 이 표에서 단위 4개 이하 커밋만 썼으므로, 같은 조건으로 보려면 `--max-units 5`를 준다. 이 숫자는 기준선 지표가 아니라 참고용이다.
- `Deps.java`의 `9ac5283a` 결과는 단위 39개, 간선 186개, 단위 사이 순환 없음이다. 모듈 안 계층 순환은 `application`↔`infra`가 `aisearch`, `basecamp`, `spot`, `trust` 네 모듈에 있다. 진단 때 숫자는 기록해 두지 않았으므로 이 값을 앞으로의 기준으로 삼는다.
