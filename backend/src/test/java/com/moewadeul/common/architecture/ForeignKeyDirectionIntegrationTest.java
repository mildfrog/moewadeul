package com.moewadeul.common.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.moewadeul.common.testsupport.IntegrationTest;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

@IntegrationTest
class ForeignKeyDirectionIntegrationTest {

    private static final Set<String> FRAMEWORK_TABLES = Set.of("SPRING_SESSION", "SPRING_SESSION_ATTRIBUTES");

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    @DisplayName("[ADR-005] 표 소유 목록은 실제 스키마의 표와 같다")
    void tableOwnersMatchSchema() {
        List<String> tables = jdbc.queryForList(
                "SELECT TABLE_NAME FROM information_schema.TABLES WHERE TABLE_SCHEMA = DATABASE()"
                        + " AND TABLE_TYPE = 'BASE TABLE'",
                String.class);
        Set<String> schemaTables = new java.util.TreeSet<>(tables);
        schemaTables.removeAll(FRAMEWORK_TABLES);
        schemaTables.remove("flyway_schema_history");

        assertThat(schemaTables).isEqualTo(new java.util.TreeSet<>(MapperTableAccessTest.TABLE_OWNERS.keySet()));
    }

    @Test
    @DisplayName("[ADR-005] 다른 모듈의 표를 가리키는 외래 키는 코드 의존 방향과 같다")
    void foreignKeysFollowModuleDependencies() {
        List<String> foreignKeys = jdbc.query(
                "SELECT TABLE_NAME, REFERENCED_TABLE_NAME, CONSTRAINT_NAME FROM information_schema.KEY_COLUMN_USAGE"
                        + " WHERE TABLE_SCHEMA = DATABASE() AND REFERENCED_TABLE_NAME IS NOT NULL",
                (rs, rowNum) -> rs.getString(1) + "|" + rs.getString(2) + "|" + rs.getString(3));

        List<String> reversed = foreignKeys.stream()
                .filter(key -> {
                    String[] parts = key.split("\\|");
                    if (FRAMEWORK_TABLES.contains(parts[0]) && FRAMEWORK_TABLES.contains(parts[1])) {
                        return false;
                    }
                    String owner = MapperTableAccessTest.TABLE_OWNERS.get(parts[0]);
                    String referencedOwner = MapperTableAccessTest.TABLE_OWNERS.get(parts[1]);
                    if (owner == null || referencedOwner == null) {
                        return true;
                    }
                    return !owner.equals(referencedOwner)
                            && !ArchitectureRules.ALLOWED_DEPENDENCIES
                                    .getOrDefault(owner, Set.of())
                                    .contains(referencedOwner);
                })
                .toList();

        assertThat(foreignKeys).isNotEmpty();
        assertThat(reversed).as("소유 모듈이 의존할 수 없는 모듈의 표를 가리키는 외래 키").isEmpty();
    }
}
