package com.moewadeul.common.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.moewadeul.common.persistence.SchemaEnumLiteralIntegrationTest.SqlSource;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SchemaEnumLiteralScanTest {

    @Test
    @DisplayName("상수가 아닌 리터럴, 대응 표에 없는 비교, 비교가 아닌 자리의 리터럴, 쓰이지 않는 대응 항목을 찾는다")
    void problemsAreFound() {
        List<String> problems = SchemaEnumLiteralIntegrationTest.problems(List.of(
                new SqlSource("생성 컬럼 member.active", "member", "(`status` = _utf8mb4\\'ACTIVE\\')"),
                new SqlSource("트리거 spot_typo", "spot", "IF new.status = 'ACTIV' THEN SET @x = 1; END IF"),
                new SqlSource("생성 컬럼 member.admin", "member", "(`role` = _utf8mb4\\'ADMIN\\')"),
                new SqlSource("트리거 spot_concat", "spot", "SET @label = CONCAT('OPEN', new.name)")));

        assertThat(problems)
                .anySatisfy(
                        problem -> assertThat(problem).startsWith("트리거 spot_typo: 'ACTIV' 은(는) SpotStatus 의 상수가 아니다"))
                .contains("생성 컬럼 member.admin: 'ADMIN' 와 비교하는 role 이(가) 대응 표에 없다(표 member)")
                .contains("트리거 spot_concat: 'OPEN' 이(가) '열 = 리터럴'이나 'IN (...)' 비교가 아닌 자리에 있어 enum과 대조하지 못했다")
                .contains("스키마에서 더는 쓰이지 않는 대응 항목: bakji_detail.v_status")
                .doesNotContain("스키마에서 더는 쓰이지 않는 대응 항목: member.status")
                .noneMatch(problem -> problem.startsWith("생성 컬럼 member.active"));
    }
}
