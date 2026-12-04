# 뫼와들 작업 안내

뫼와들은 백패커가 야영지를 찾고 동행과 행사를 신청하는 서비스다. 백엔드는 Java 25·Spring Boot 4·MySQL 8.4(`backend/`), 프론트엔드는 React·Vite·TypeScript(`frontend/`)다. 설계 문서는 저장소 밖에 있으니 이 파일과 코드, 테스트를 근거로 판단한다.

## 모듈 경계

- 최상위 패키지가 모듈이고, 모듈 안은 기능 패키지와 계층 패키지로 나눈다(`com.moewadeul.<모듈>.<기능>.<계층>`). 계층 패키지는 `presentation`·`application`·`domain`·`infrastructure` 넷이고, 클래스는 역할에 맞는 계층 패키지에 둔다. 컨트롤러와 `*Request`·`*Response`는 presentation, `@Service`와 `*Service`·`*Command`·`*Result`는 application, `@Entity`와 애그리거트 저장소(`*Repository` 인터페이스)는 domain, `@Mapper`·`*Row`·외부 클라이언트·손으로 쓴 저장소 구현은 infrastructure이고, 어디에도 맞지 않으면 domain에 둔다. 판정 표는 `ArchitectureRules`에 있고, 배치 규칙이 이 표로 클래스가 놓인 패키지를 검사한다. 애그리거트 저장소는 Spring Data의 `Repository<엔티티, ID>`만 상속하고 호출하는 메서드만 선언한다(`@Query`·`@Lock`도 여기에 단다). `JpaRepository`·`CrudRepository`·`PagingAndSortingRepository`를 상속하면 메서드가 통째로 열리므로 infrastructure로 보고, application은 그런 저장소를 쓰지 않는다. 역할과 패키지가 어긋나면 표를 넓히지 말고 클래스 이름이나 위치를 고친다. `common`은 계층 패키지 없이 기술 단위(`security`·`error`·`storage` 등)와, 둘 이상의 모듈이 함께 쓰는 값과 계약만 담은 공유 커널(`event`·`profile`·`schedule`·`image`)로 나눈다. 한 모듈만 쓰게 된 커널 클래스나 오류 코드는 그 모듈로 옮긴다. 두 표는 `ArchitectureRules`에 있다. common은 DB 표와 스프링 빈을 가진 도메인 기능을 두지 않는다. 그런 기능은 모듈로 만든다(예: 감사 로그는 admin, outbox 기록은 outbox, 신고·검토는 moderation).
- 같은 모듈 안의 기능 패키지는 한 방향으로만 의존한다. 두 기능이 서로를 쓰게 되면 공통 부분을 아래 기능으로 내리거나, 둘을 함께 쓰는 일을 위 기능으로 올린다(예: program은 catalog ← enrollment ← query ← management). 아래 기능이 위 기능의 판단을 받아야 하면 아래 기능의 domain에 인터페이스를 두고 위 기능이 구현한다(예: trust.companion의 `TrustLevelGate`를 trust.profile의 `TrustSummaryService`가 구현). 순환은 `ArchitectureTest`가 예외 없이 막는다.
- 모듈 경계는 Spring Modulith로 검사한다. 다른 모듈은 그 모듈이 `@NamedInterface(name = "api", propagate = false)`를 붙인 타입으로만 부른다. 중첩 타입도 따로 붙여야 열린다. 허용된 모듈 의존은 각 모듈 루트의 `package-info.java`에 `@ApplicationModule(allowedDependencies = {...})`로 적는다. 대상은 `"member :: api"`처럼 api를 지정하고, api 타입이 없어 표 읽기나 외래 키로만 의존하는 모듈은 이름만, `common`은 늘 `"common"`으로 적는다. 선언에 없는 의존이 필요하면 코드를 고치기 전에 이슈에 적고 멈춘다. 매퍼 SQL로 다른 모듈의 표를 읽는 것과 외래 키로 가리키는 것도 의존이다. 읽거나 가리키는 모듈이 그 모듈에 의존할 수 있을 때만 하고, `MapperTableAccessTest`와 `ForeignKeyDirectionIntegrationTest`가 검사한다. 여러 모듈의 표를 모아 보여 주는 화면 조회는 그 모듈들 위의 모듈에 둔다(예: 장소 상세는 spotdetail).
- 관리자 API는 그 기능을 가진 모듈 안에 둔다. 관리자 응답에는 회원 이메일과 연락 수단을 넣지 않는다.
- `@Transactional`은 application 계층 클래스에만 둔다. 트랜잭션은 기본으로 서비스 메서드의 `@Transactional`로 연다. 해시 계산·외부 호출·건마다 커밋하는 반복처럼 트랜잭션 밖에서 해야 할 일이 있으면, 그 메서드는 `OutsideTransaction.require`로 밖임을 확인하고 같은 서비스 안에서 `TransactionTemplate`으로 필요한 구간만 감싼다. 트랜잭션을 여는 일만 맡는 클래스를 따로 두지 않는다.
- `@Scheduled` 작업은 `ScheduledJobRunner`를 거친다. 현재 시각은 주입한 `Clock`으로만 얻는다.
- 모듈의 public 최상위 클래스는 자기 패키지 밖의 운영 코드나 테스트 코드에서 쓰여야 한다. 자기 계층 패키지에서만 쓰면 `public`을 붙이지 않는다(package-private). 스프링이 만드는 빈도 같다. 테스트는 대상 클래스와 같은 계층 패키지에 둔다.
- 이 규칙들은 `ArchitectureTest`가 CI에서 검사한다. 모듈 경계는 `ApplicationModules.verify()`, 나머지는 ArchUnit 규칙이다.

## 보안

- 새 API 경로는 `backend/src/test/java/com/moewadeul/common/security/AuthorizationMatrix.java`에 접근 등급과 함께 넣는다. 빠지면 `EndpointAuthorizationCoverageIntegrationTest`가 실패한다.
- 비밀값은 코드·설정·테스트·로그에 넣지 않는다. 설정은 환경 변수로 받고 예시는 `backend/.env.example`에 이름만 적는다. CI의 `secret-scan`(gitleaks)이 전체 이력을 검사한다.
- 개인정보(연계정보, 이메일, 전화번호)는 로그에 남기지 않는다.

## DB

- 스키마 변경은 `backend/src/main/resources/db/migration/`에 새 Flyway 파일로만 한다. 이미 있는 마이그레이션은 고치지 않는다. 번호는 가장 큰 번호 다음이다.
- MySQL은 외래 키가 자동으로 만든 인덱스를, 같은 열로 시작하는 새 인덱스가 생기면 스스로 지운다. 그 인덱스를 다시 `DROP INDEX`하지 않는다. AI가 이 DROP을 넣어 마이그레이션과 통합 테스트가 실패한 적이 있다(PR #696, `V58__community_comment_post_status_index.sql`).
- 인덱스나 쿼리를 바꾸면 `EXPLAIN`으로 쓰는 인덱스를 확인하는 통합 테스트를 함께 둔다.

## 테스트와 검증

- `cd backend && ./gradlew test`는 단위 테스트만 돈다(`integration`·`ai-eval` 태그 제외).
- `./gradlew integrationTest`는 Testcontainers로 MySQL을 띄우는 통합 테스트를 포크 여러 개로 나눠 돈다. 스레드를 여럿 띄우는 통합 테스트는 `@Tag("concurrency")`를 달고(`TestCodeConventionTest`가 검사한다) `./gradlew concurrencyTest`가 한 JVM에서 순서대로 돈다. 둘 다 Docker가 필요하다.
- `./gradlew check`가 단위·통합·포맷(Spotless)·커버리지를 모두 돈다. PR은 CI의 `check`가 통과해야 머지된다. 포맷이 어긋나면 `./gradlew spotlessApply`.
- `aiSearchEval`은 실제 OpenAI API를 불러 비용이 드니 돌리지 않는다.
- 프론트엔드는 `cd frontend && npm ci && npm run build && npm run lint && npm test && npm run format:check`.
- 구조 규칙(모듈·기능·계층 배치와 의존)에는 기존 위반을 봐주는 동결 기록이나 예외 표를 두지 않는다. 규칙을 새로 만들면 위반을 먼저 모두 고친다. 개인정보 규칙처럼 이름만으로 판정할 수 없는 필드를 받아 주는 예외는 이유와 함께 표에 적고, 쓰이지 않는 항목이 남으면 실패하게 둔다(예: `ADMIN_RESPONSE_EXEMPTIONS`).
- 동시성 문제를 고칠 때는 고치기 전에 실패하는 통합 테스트를 먼저 커밋하고, 고친 뒤 통과하는 순서로 쌓는다.
- 테스트의 `@DisplayName`에는 기능·정책 ID를 앞에 붙인다(예: `[NFR-07]`).
- 화면 흐름 검증은 `.claude/skills/verify-moewadeul/`, 부하 측정은 `backend/load-test/README.md`를 따른다.

## PR

- 브랜치는 `develop`에서 만들고 PR도 `develop`으로 연다. `main`은 릴리스 브랜치로만 받는다.
- PR 본문은 `.github/pull_request_template.md`를 채운다. 테스트하지 못한 것은 "확인하지 않은 것"으로 따로 적는다.
- 주석은 코드로 드러나지 않는 이유만 남긴다.
- 화면 문구와 문서는 한국어 표준 맞춤법을 따른다.
