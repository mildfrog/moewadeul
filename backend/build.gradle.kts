// Spring Boot 플러그인의 buildpack 의존성이 commons-lang3 3.16.0을 끌어온다. 빌드 클래스패스에만 있지만 Dependabot 경보(CVE, 3.18.0에서 고침)를 닫으려고 올린다.
buildscript {
    dependencies {
        constraints {
            classpath("org.apache.commons:commons-lang3:3.22.0")
        }
    }
}

plugins {
    java
    jacoco
    id("org.springframework.boot") version "4.2.0"
    id("io.spring.dependency-management") version "1.1.7"
    id("com.diffplug.spotless") version "8.12.0"
}

group = "com.moewadeul"
version = "0.0.1-SNAPSHOT"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

repositories {
    mavenCentral()
}

dependencies {
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.springframework.boot:spring-boot-starter-flyway")
    implementation("org.flywaydb:flyway-mysql")
    implementation("org.hibernate.orm:hibernate-spatial")
    implementation("org.mybatis.spring.boot:mybatis-spring-boot-starter:4.1.0")
    implementation("org.springdoc:springdoc-openapi-starter-webmvc-ui:3.2.1")
    implementation("org.springframework.boot:spring-boot-starter-security")
    implementation("org.springframework.boot:spring-boot-starter-session-jdbc")
    implementation("org.springframework.boot:spring-boot-starter-mail")
    // 기상청·천문연 결과를 메모리에 잠시 둔다. 버전은 Spring Boot가 관리한다.
    implementation("com.github.ben-manes.caffeine:caffeine")
    // AWS SDK는 Spring Boot가 버전을 관리하지 않는다. BOM으로 SDK 모듈들의 버전을 하나로 맞춘다.
    implementation(platform("software.amazon.awssdk:bom:2.59.10"))
    implementation("software.amazon.awssdk:s3")

    compileOnly("org.projectlombok:lombok")
    annotationProcessor("org.projectlombok:lombok")
    runtimeOnly("com.mysql:mysql-connector-j")
    runtimeOnly("io.micrometer:micrometer-registry-prometheus")

    testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
    testImplementation("org.springframework.boot:spring-boot-starter-security-test")
    testImplementation("org.springframework.boot:spring-boot-testcontainers")
    testImplementation("org.testcontainers:testcontainers-mysql")
    testImplementation("com.tngtech.archunit:archunit:1.5.1")
    testImplementation("org.wiremock:wiremock-standalone:3.13.2")
    testCompileOnly("org.projectlombok:lombok")
    testAnnotationProcessor("org.projectlombok:lombok")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<Test> {
    useJUnitPlatform()
    inputs.files(
        "../deploy/grafana/alert-rules.json",
        "../deploy/backup/backup.sh",
        "../frontend/src/features/notification/notificationLabels.ts",
        "../frontend/openapi.json",
    ).withPathSensitivity(PathSensitivity.RELATIVE).withPropertyName("repoFilesReadByTests")
}

tasks.test {
    useJUnitPlatform {
        excludeTags("integration", "ai-eval")
    }
}

// 동결 규칙의 기록(src/test/resources/archunit_store)은 기본으로 읽기 전용이다(archunit.properties). CI는 이 옵션을 주지 않는다.
// 새 동결 규칙을 만들거나 고친 위반을 기록에서 지울 때만 로컬에서 -PupdateArchUnitStore 로 돌린다.
if (providers.gradleProperty("updateArchUnitStore").isPresent) {
    tasks.withType<Test>().configureEach {
        systemProperty("archunit.freeze.store.default.allowStoreCreation", "true")
        systemProperty("archunit.freeze.store.default.allowStoreUpdate", "true")
    }
}

// OpenApiSpecSnapshotIntegrationTest가 frontend/openapi.json을 새로 쓰게 한다. 백엔드 API를 일부러 바꿨을 때만 로컬에서 준다.
if (providers.gradleProperty("updateOpenApi").isPresent) {
    tasks.withType<Test>().configureEach { systemProperty("updateOpenApi", "true") }
}

// 통합 테스트 공통 설정이다. 우리는 UTC가 아닌 JVM에서도 시각이 UTC로 저장되는지 확인하려고, 일부러 한국 표준시(KST)로 JVM을 띄운다.
// 캐시된 스프링 컨텍스트가 늘면 기본 512MB 힙에서 KmaClientIntegrationTest가 OOM이나 시간 초과로 끝났다(#839).
fun Test.useIntegrationJvm() {
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = sourceSets.test.get().runtimeClasspath
    jvmArgs("-Duser.timezone=Asia/Seoul")
    maxHeapSize = "1g"
    shouldRunAfter(tasks.test)
    onlyTestShard()
    // 모듈 단위로 --tests를 주면 그 모듈에 동시성 테스트가 없어 한쪽 태스크가 고를 테스트가 없을 수 있다(tools/ai-harness 게이트).
    filter.isFailOnNoMatchingTests = false
}

// CI는 통합 테스트를 러너 여러 대에 나눠 -PtestShard=1/2처럼 넘긴다. 패키지를 뺀 클래스 이름의 해시로 나눈다.
// 11-30 실행 시간으로 견줘 보니 패키지까지 넣은 해시보다 조각 사이 시간이 고르게 나뉘었다(통합 3.1분/3.1분).
val testShard = providers.gradleProperty("testShard").orNull?.split("/")?.map(String::toInt)

fun Test.onlyTestShard() {
    val (index, count) = testShard ?: return
    exclude { element ->
        val topLevelClass = element.name.removeSuffix(".class").substringBefore('$')
        element.name.endsWith(".class") && Math.floorMod(topLevelClass.hashCode(), count) != index - 1
    }
}

val integrationTest by tasks.registering(Test::class) {
    description = "Testcontainers가 필요한 통합 테스트를 포크 여러 개로 나눠 실행한다. Docker가 필요하다."
    group = "verification"
    useIntegrationJvm()
    useJUnitPlatform {
        includeTags("integration")
        excludeTags("measure", "concurrency")
    }
    // 포크마다 자기 MySQL 컨테이너를 띄운다(MySqlTestContainerConfig). 코어 하나는 함께 도는 concurrencyTest 몫으로 남긴다.
    maxParallelForks = (Runtime.getRuntime().availableProcessors() - 1).coerceAtLeast(1)
}

// 스레드를 여럿 띄우는 통합 테스트는 다른 포크와 CPU를 다투면 타이밍이 흔들려서 한 JVM에서 순서대로 돌린다.
// 어느 테스트가 여기에 오는지는 TestCodeConventionTest가 정한다.
val concurrencyTest by tasks.registering(Test::class) {
    description = "concurrency 태그가 붙은 통합 테스트를 한 JVM에서 순서대로 실행한다. Docker가 필요하다."
    group = "verification"
    useIntegrationJvm()
    useJUnitPlatform {
        includeTags("concurrency")
        excludeTags("measure")
    }
}

// 경합을 라운드 수만큼 되풀이해 결과를 세는 측정이다(사례 3). 회귀 테스트가 아니라 check에 넣지 않는다. 결과는 build/measure/*.json.
val measureRounds by tasks.registering(Test::class) {
    description = "행사 자리 경합을 -Drounds=N번 되풀이해 결과를 센다. Docker가 필요하다."
    group = "verification"
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = sourceSets.test.get().runtimeClasspath
    useJUnitPlatform {
        includeTags("measure")
    }
    systemProperty("rounds", System.getProperty("rounds", "1000"))
    jvmArgs("-Duser.timezone=Asia/Seoul")
    maxHeapSize = "1g"
    outputs.upToDateWhen { false }
    testLogging {
        showStandardStreams = true
    }
}

// 실제 OpenAI를 호출해 문장 해석 정확도를 재는 평가다. 비용이 들어서 check에는 넣지 않고, OPENAI_API_KEY를 넣고 직접 실행한다.
val aiSearchEval by tasks.registering(Test::class) {
    description = "OpenAI를 실제로 호출해 AI 검색 문장 해석 정확도를 평가한다. OPENAI_API_KEY가 필요하다."
    group = "verification"
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = sourceSets.test.get().runtimeClasspath
    useJUnitPlatform {
        includeTags("ai-eval")
    }
    outputs.upToDateWhen { false }
    testLogging {
        showStandardStreams = true
    }
}

// 운영 이미지(Dockerfile)는 build/libs에 있는 jar 하나를 가져간다. 그래서 실행할 수 없는 plain jar는 만들지 않는다.
tasks.jar {
    enabled = false
}

jacoco {
    // JaCoCo는 Java 25 클래스 파일을 0.8.14부터 정식 지원한다.
    toolVersion = "0.8.15"
}

tasks.jacocoTestReport {
    // 단위 테스트와 통합 테스트의 실행 정보를 한 리포트로 합친다. 참고용이라 우리는 기준선을 두지 않는다.
    dependsOn(tasks.test, integrationTest, concurrencyTest)
    executionData(tasks.test.get(), integrationTest.get(), concurrencyTest.get())
    reports {
        xml.required = true
        html.required = true
    }
}

// CI의 check 작업은 다른 러너가 올린 실행 정보와 클래스 파일로 리포트를 합친다. 실행 정보의 클래스 ID가 맞아야 해서 다시 컴파일한 클래스는 쓰지 않는다.
tasks.register<JacocoReport>("jacocoMergedReport") {
    val coverage = layout.projectDirectory.dir(providers.gradleProperty("coverageDir").orElse("../coverage"))
    executionData(coverage.map { it.asFileTree.matching { include("**/*.exec") } })
    classDirectories.setFrom(coverage.map { it.dir("jacoco-unit/classes/java/main") })
    sourceDirectories.setFrom(layout.projectDirectory.dir("src/main/java"))
    reports {
        xml.required = true
        html.required = true
    }
}

tasks.check {
    dependsOn(integrationTest, concurrencyTest, tasks.jacocoTestReport)
}

spotless {
    java {
        target("src/**/*.java")
        palantirJavaFormat("2.101.0")
        removeUnusedImports()
        trimTrailingWhitespace()
        endWithNewline()
    }
}
