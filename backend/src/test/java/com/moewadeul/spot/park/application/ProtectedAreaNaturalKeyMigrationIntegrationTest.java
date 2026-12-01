package com.moewadeul.spot.park.application;

import static com.moewadeul.common.testsupport.ProtectedAreaFixture.aProtectedArea;
import static com.moewadeul.common.testsupport.SpotFixture.aSpot;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.moewadeul.common.testsupport.IntegrationTest;
import com.moewadeul.common.testsupport.ProtectedAreaFixture;
import com.moewadeul.common.testsupport.SpotFixture;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.mysql.MySQLContainer;

// 공유 DB는 이미 최신 버전이라 V55 직전 상태를 만들 수 없다. 그래서 같은 컨테이너에 빈 스키마를 따로 만들어 V54까지 올린다.
@IntegrationTest
class ProtectedAreaNaturalKeyMigrationIntegrationTest {

    private static final String SCHEMA = "protected_area_migration";

    @Autowired
    MySQLContainer mysql;

    JdbcTemplate root;
    DriverManagerDataSource dataSource;
    JdbcTemplate jdbcTemplate;
    SpotFixture spotFixture;
    ProtectedAreaFixture protectedAreaFixture;

    @BeforeEach
    void createSchema() {
        root = new JdbcTemplate(dataSourceFor(""));
        root.execute("DROP DATABASE IF EXISTS " + SCHEMA);
        root.execute("CREATE DATABASE " + SCHEMA);
        dataSource = dataSourceFor(SCHEMA);
        jdbcTemplate = new JdbcTemplate(dataSource);
        spotFixture = new SpotFixture(jdbcTemplate);
        protectedAreaFixture = new ProtectedAreaFixture(jdbcTemplate);
        migrateTo("54");
    }

    @AfterEach
    void dropSchema() {
        root.execute("DROP DATABASE IF EXISTS " + SCHEMA);
    }

    @Test
    @DisplayName("자연 키가 같은 경계가 여러 행이면 가장 작은 id만 남기고, 지운 행을 가리키던 장소는 남은 행을 가리킨다")
    void duplicatesCollapseToSmallestIdAndSpotsFollow() {
        // given
        long kept = protectedAreaFixture.insert(aProtectedArea().name("지리산"));
        long duplicate = protectedAreaFixture.insert(aProtectedArea().name("지리산"));
        long otherType = protectedAreaFixture.insert(
                aProtectedArea().areaType("PROVINCIAL_PARK").name("지리산"));
        long unrelated = protectedAreaFixture.insert(aProtectedArea().name("설악산"));
        long spotOnDuplicate = spotFixture.insert(aSpot().parkWarning(true).protectedAreaId(duplicate));
        long spotOnKept = spotFixture.insert(aSpot().parkWarning(true).protectedAreaId(kept));
        long spotOnUnrelated = spotFixture.insert(aSpot().parkWarning(true).protectedAreaId(unrelated));

        // when
        migrateTo("55");

        // then
        assertThat(jdbcTemplate.queryForList("SELECT id FROM protected_area ORDER BY id", Long.class))
                .containsExactly(kept, otherType, unrelated);
        assertThat(protectedAreaIdOf(spotOnDuplicate)).isEqualTo(kept);
        assertThat(protectedAreaIdOf(spotOnKept)).isEqualTo(kept);
        assertThat(protectedAreaIdOf(spotOnUnrelated)).isEqualTo(unrelated);
        assertThat(versionOf(spotOnDuplicate)).isEqualTo(1);
        assertThat(versionOf(spotOnKept)).isZero();
    }

    @Test
    @DisplayName("마이그레이션 뒤에는 출처, 구분, 이름이 같은 경계를 두 번째로 넣으면 DB가 거부한다")
    void secondRowWithSameNaturalKeyIsRejected() {
        // given
        migrateTo("55");
        protectedAreaFixture.insert(aProtectedArea().name("지리산"));

        // when & then
        assertThatThrownBy(() -> protectedAreaFixture.insert(aProtectedArea().name("지리산")))
                .isInstanceOf(DuplicateKeyException.class);
    }

    private DriverManagerDataSource dataSourceFor(String schema) {
        return new DriverManagerDataSource(
                "jdbc:mysql://" + mysql.getHost() + ":" + mysql.getMappedPort(MySQLContainer.MYSQL_PORT) + "/" + schema
                        + "?useSSL=false&allowPublicKeyRetrieval=true",
                "root",
                mysql.getPassword());
    }

    private void migrateTo(String version) {
        Flyway.configure().dataSource(dataSource).target(version).load().migrate();
    }

    private long versionOf(long spotId) {
        return jdbcTemplate.queryForObject("SELECT version FROM spot WHERE id = ?", Long.class, spotId);
    }

    private long protectedAreaIdOf(long spotId) {
        return jdbcTemplate.queryForObject("SELECT protected_area_id FROM spot WHERE id = ?", Long.class, spotId);
    }
}
