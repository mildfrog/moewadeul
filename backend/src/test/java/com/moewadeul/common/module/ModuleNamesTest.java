package com.moewadeul.common.module;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ModuleNamesTest {

    @Test
    @DisplayName("[ADR-005] 클래스의 모듈은 뿌리 패키지 바로 아래 패키지 이름이다")
    void moduleIsFirstPackageUnderRoot() {
        assertThat(ModuleNames.of(ModuleNamesTest.class)).isEqualTo("common");
        assertThat(ModuleNames.of("com.moewadeul", "com.moewadeul.basecamp.lifecycle.application"))
                .isEqualTo("basecamp");
        assertThat(ModuleNames.of("com.moewadeul", "com.moewadeul.trust")).isEqualTo("trust");
    }

    @Test
    @DisplayName("[ADR-005] 뿌리 패키지 밖의 클래스는 모듈을 정할 수 없어 거부한다")
    void packageOutsideRootIsRejected() {
        assertThatThrownBy(() -> ModuleNames.of(String.class)).isInstanceOf(IllegalArgumentException.class);
    }
}
