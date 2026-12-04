package com.moewadeul.common.module;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.moewadeul.outbox.event.application.OutboxSubscriptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ModuleNamesTest {

    @Test
    @DisplayName("클래스의 모듈은 뿌리 패키지 바로 아래 패키지 이름이다")
    void moduleIsFirstPackageUnderRoot() {
        assertThat(ModuleNames.of(ModuleNamesTest.class)).isEqualTo("common");
        assertThat(ModuleNames.of(OutboxSubscriptions.class)).isEqualTo("outbox");
    }

    @Test
    @DisplayName("뿌리 패키지 밖의 클래스는 모듈을 정할 수 없어 거부한다")
    void packageOutsideRootIsRejected() {
        assertThatThrownBy(() -> ModuleNames.of(String.class)).isInstanceOf(IllegalArgumentException.class);
    }
}
