# 뫼와들 작업 안내

뫼와들은 백패커가 야영지를 찾고 동행과 행사를 신청하는 서비스다. 백엔드는 Java 25·Spring Boot 4·MySQL 8.4(`backend/`), 프론트엔드는 React·Vite·TypeScript(`frontend/`)다. 설계 문서는 저장소 밖에 있으니 이 파일과 코드, 테스트를 근거로 판단한다.

## 모듈 경계

- 최상위 패키지가 모듈이고, 모듈 안은 기능 패키지와 계층 패키지로 나눈다(`com.moewadeul.<모듈>.<기능>.<계층>`). 계층 패키지는 `presentation`·`application`·`domain`·`infrastructure` 넷이고, `common`을 뺀 모듈의 클래스는 모두 그중 하나에 두고, 역할에 따라 `@Controller`·`@ControllerAdvice`는 presentation, `@Service`는 application, `@Entity`·`@Embeddable`·`@MappedSuperclass`와 애그리거트 저장소는 domain, `@Mapper`와 `@Repository`는 infrastructure에 둔다. 애그리거트 저장소는 Spring Data의 `Repository<엔티티, ID>`를 상속하고 `CrudRepository`·`PagingAndSortingRepository`는 상속하지 않는다. `JpaRepository`·`CrudRepository`·`PagingAndSortingRepository`를 상속하면 메서드가 통째로 열리므로 infrastructure에 두고, application은 그런 저장소를 쓰지 않는다. 계층 의존은 이렇게 제한한다. presentation은 어느 계층에서도 쓸 수 없고, application은 presentation과 infrastructure에서만, infrastructure는 application에서만 쓸 수 있다. domain의 Spring Data 저장소와 `common.storage`·`common.mail`은 presentation이 쓸 수 없다. `common`에는 DB 표를 가진 기능을 두지 않는다. 그런 기능은 모듈로 만든다(예: 감사 로그는 admin, outbox 기록은 outbox, 신고·검토는 moderation).
- 기능 패키지(`<모듈>.<기능>`, common 제외)는 모듈 안팎을 가리지 않고 서로 순환해서 의존하지 않는다.
- 모듈 경계는 Spring Modulith로 검사한다. 다른 모듈은 그 모듈이 `@NamedInterface(name = "api", propagate = false)`를 붙인 타입으로만 부른다. 중첩 타입도 따로 붙여야 열린다. `@NamedInterface`는 `package-info.java`가 아니라 타입에 단다. 허용된 모듈 의존은 각 모듈 루트의 `package-info.java`에 `@ApplicationModule(allowedDependencies = {...})`로 적는다. OPEN 모듈은 `common` 하나뿐이고, 허용 의존 선언끼리도 순환하지 않는다. 매퍼 SQL은 자기 모듈이 소유한 표에만 쓴다. 다른 모듈의 표를 읽는 것과 외래 키로 가리키는 것도 의존이라, 읽거나 가리키는 모듈이 그 모듈에 의존할 수 있을 때만 한다.
- 관리자 API 응답에는 회원의 이메일·연락 수단·연계정보를 넣지 않는다.
- `@Transactional`은 application 계층의 클래스와 메서드에만 둔다.
- `@Scheduled` 메서드와 `ScheduledTaskRegistrar`로 등록한 작업은 `ScheduledJobRunner`를 거친다. `@Scheduled` cron 작업은 `cron = "${속성:기본 표현식}"`으로 쓰고 `zone = KoreaTime.ZONE_ID`로 한국 시간에 돌며, 새로 만들면 `ScheduledJobCronContractTest`의 목록에 넣는다. 자주 도는 작업은 표현식을, 나머지는 하루 주기를 지킨다. 현재 시각은 주입한 `Clock`으로만 얻는다(`ClockConfig` 밖에서는 `now()`·`Clock.system*`·`System.currentTimeMillis()`를 직접 부르지 않는다).
- 스캔되는 빈은 이름이 겹치지 않게 하고, JDK 프록시가 구현하는 public 매퍼·저장소의 메서드 시그니처에는 public 타입만 쓴다.
- 외부 API에 `@ConcurrencyLimit`를 달거나 한도를 바꾸면, 그 대기 스레드와 날씨 캐시 대기 수(`WeatherCaches.MAX_WAITERS`)를 모두 더해도 운영 Tomcat 스레드에 DB만 쓰는 요청 몫(10개)이 남게 `application-prod.yml`의 `server.tomcat.threads.max`를 맞춘다. 행 잠금 쓰기 허가 수(`moewadeul.row-lock-writes.max-concurrent-writes`)를 바꾸면 운영 커넥션 풀에 읽기 몫 4개가 남게 `spring.datasource.hikari.maximum-pool-size`를 맞춘다.
- 위 규칙은 모두 CI의 테스트가 검사한다. 모듈 경계는 `ApplicationModules.verify()`와 `ArchitectureTest`, 계층·배치·순환·트랜잭션·스케줄러·시계·빈 이름·프록시 시그니처·관리자 응답은 `ArchitectureTest`(ArchUnit), 표 읽기·쓰기와 외래 키는 `MapperTableAccessTest`와 `ForeignKeyDirectionIntegrationTest`, `@Scheduled` cron의 형식·시간대·주기·목록은 `ScheduledJobCronContractTest`, 스레드 몫은 `ExternalWaitThreadBudgetTest`, 커넥션 몫은 `RowLockWriteConnectionBudgetTest`가 본다.
- 고치는 방법(검사 없음)
  - 두 기능이 서로를 쓰게 되면 공통 부분을 아래 기능으로 내리거나, 둘을 함께 쓰는 일을 위 기능으로 올린다(예: program은 catalog ← enrollment ← query ← management). 아래 기능이 위 기능의 판단을 받아야 하면 아래 기능의 domain에 인터페이스를 두고 위 기능이 구현한다(예: trust.companion의 `TrustLevelGate`를 trust.profile의 `TrustSummaryService`가 구현).
  - 선언에 없는 모듈 의존이 필요하면 코드를 고치기 전에 이슈에 적고 멈춘다. 선언 대상은 `"member :: api"`처럼 api를 지정하고, api 타입이 없어 표 읽기나 외래 키로만 의존하는 모듈은 이름만, `common`은 `"common"`으로 적는다.
  - 다른 모듈 표를 읽어야 하는데 의존할 수 없으면 조회를 그 모듈들 위의 모듈로 옮긴다(예: 장소 상세는 spotdetail).
  - 애그리거트 저장소에는 호출하는 메서드만 선언하고 `@Query`·`@Lock`도 여기에 단다. `common`은 계층 패키지 없이 기술 단위(`security`·`error`·`storage` 등)로 나눈다.

## 보안

- 새 API 경로는 `backend/src/test/java/com/moewadeul/common/security/AuthorizationMatrix.java`에 접근 등급과 함께 넣는다. 빠지면 `EndpointAuthorizationCoverageIntegrationTest`가 실패한다.
- 비밀값은 코드·설정·테스트·로그에 넣지 않는다. 설정은 환경 변수로 받고 예시는 `backend/.env.example`에 이름만 적는다. CI의 `secret-scan`(gitleaks)이 전체 이력을 검사한다.
- 개인정보(연계정보, 이메일, 전화번호)는 로그에 남기지 않는다. 로그 호출에 넘기는 값은 `LogPersonalDataTest`가 검사한다.

## DB

- 스키마 변경은 `backend/src/main/resources/db/migration/`에 새 Flyway 파일로만 한다. 이미 있는 마이그레이션은 고치지 않는다. 번호는 가장 큰 번호 다음이다. 둘은 테스트가 아니라 운영 기동 때 Flyway가 막는다(기본값 `validate-on-migrate` 켜짐, `out-of-order` 꺼짐).
- 직전 릴리스 앱과 함께 돌 수 없는 변경(기본값 없는 NOT NULL 컬럼 추가, 기존 컬럼을 NOT NULL로 변경, 컬럼·표 이름 변경이나 삭제)은 두 릴리스로 나누고, 마지막 마이그레이션에 `-- contract: 이유`를 적는다(`backend/MIGRATIONS.md`, `MigrationCompatibilityRuleTest`).
- 새 표를 만들면 `MapperTableAccessTest.TABLE_OWNERS`에 소유 모듈을 적는다. 빠지면 `ForeignKeyDirectionIntegrationTest`가 실패한다.
- spot 행을 고치는 MyBatis UPDATE는 `version`을 1 올린다(`SpotVersionBumpMapperTest`).
- MySQL은 외래 키가 자동으로 만든 인덱스를, 같은 열로 시작하는 새 인덱스가 생기면 스스로 지운다. 그 인덱스를 다시 `DROP INDEX`하지 않는다. AI가 이 DROP을 넣어 마이그레이션과 통합 테스트가 실패한 적이 있다(PR #696, `V58__community_comment_post_status_index.sql`).
- 인덱스나 쿼리를 바꾸면 `EXPLAIN`으로 쓰는 인덱스를 확인하는 통합 테스트를 함께 둔다. 위의 `DROP INDEX` 금지와 이 줄은 검사가 없어 리뷰가 본다.
- 매퍼의 `${}`는 공용 `<sql>` 조각 안에서 include의 글자 property로만 쓴다. 실행 시점 값으로 채워야 하는 조각은 이유와 함께 `MapperDollarSubstitutionTest.EXEMPTIONS`에 적는다. enum 열과 비교하는 문자열은 매퍼 SQL과 마이그레이션의 생성 컬럼·트리거 모두 그 enum의 상수로만 쓰고(생성 컬럼·트리거의 새 비교는 `SchemaEnumLiteralIntegrationTest.ENUM_BY_COMPARED_EXPRESSION`에 적는다), 엔티티 없이 MyBatis로만 쓰는 표의 열을 문자열과 비교하면 그 표와 enum 열을 `MapperEnumLiteralTest.NON_ENTITY_ENUM_COLUMNS`에 적는다. 표 사이 조인은 쉼표 대신 `JOIN`으로 쓴다(`MapperTableAccessTest`).

## 테스트와 검증

- `cd backend && ./gradlew test`는 단위 테스트만 돈다(`integration`·`ai-eval` 태그 제외).
- `./gradlew integrationTest`는 Testcontainers로 MySQL을 띄우는 통합 테스트를 포크 여러 개로 나눠 돈다. 스레드를 여럿 띄우는 통합 테스트는 `@Tag("concurrency")`를 달고(`TestCodeConventionTest`가 검사한다) `./gradlew concurrencyTest`가 한 JVM에서 순서대로 돈다. 둘 다 Docker가 필요하다.
- `./gradlew check`가 단위·통합·포맷(Spotless)·커버리지를 모두 돈다. PR은 CI의 `check`가 통과해야 머지된다. 포맷이 어긋나면 `./gradlew spotlessApply`.
- `aiSearchEval`은 실제 OpenAI API를 불러 비용이 드니 돌리지 않는다.
- 프론트엔드는 `cd frontend && npm ci && npm run build && npm run lint && npm test && npm run format:check`. `features/*`끼리는 순환 import하지 않고, `components`·`lib`·`api`·`map`은 `features`를 import하지 않는다(`src/architecture.test.ts`).
- 구조 규칙(모듈·기능·계층 배치와 의존)에는 기존 위반을 봐주는 동결 기록이나 예외 표를 두지 않는다. 규칙을 새로 만들면 위반을 먼저 모두 고친다. 개인정보 규칙처럼 이름만으로 판정할 수 없는 필드를 받아 주는 예외는 이유와 함께 표에 적고, 쓰이지 않는 항목이 남으면 실패하게 둔다(예: `ADMIN_RESPONSE_EXEMPTIONS`).
- 동시성 문제를 고칠 때는 고치기 전에 실패하는 통합 테스트를 먼저 커밋하고, 고친 뒤 통과하는 순서로 쌓는다.
- 테스트에서 CSRF 토큰은 `TestCsrf.csrf()`로 넣는다. 테스트 코드는 `Class.getInterfaces()`를 부르지 않는다. 빈의 인터페이스를 모두 감싸는 프록시를 막기 위해서다(`TestCodeConventionTest`).
- 화면 흐름 검증은 `.claude/skills/verify-moewadeul/`, 부하 측정은 `backend/load-test/README.md`를 따른다.

## PR

- 브랜치는 `develop`에서 만들고 PR도 `develop`으로 연다. `main`은 릴리스 브랜치로만 받는다.
- PR 본문은 `.github/pull_request_template.md`를 채운다. 테스트하지 못한 것은 "확인하지 않은 것"으로 따로 적는다.
- 주석은 코드로 드러나지 않는 이유만 남긴다.
- 화면 문구와 문서는 한국어 표준 맞춤법을 따른다.
