package com.moewadeul.common.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.moewadeul.common.testsupport.IntegrationTest;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;

// 프론트 API 타입(frontend/src/api/generated)은 이 스냅샷에서 생성한다. 백엔드 응답이 바뀌면 이 테스트가 실패하고,
// 스냅샷을 새로 쓴 뒤 `npm run gen:api`로 타입을 다시 만들면 프론트 컴파일이 어긋난 곳을 알려 준다.
// 새로 쓰려면 `./gradlew integrationTest --tests '*OpenApiSpecSnapshotIntegrationTest' -PupdateOpenApi`.
@IntegrationTest
@AutoConfigureMockMvc
class OpenApiSpecSnapshotIntegrationTest {

    private static final Path SNAPSHOT = Path.of("../frontend/openapi.json");

    // springdoc은 JsonNode 같은 타입의 속성 순서를 실행마다 다르게 내보낸다. 맵을 키 순서로 다시 쓰면 실행마다 같은 파일이 나온다.
    private final JsonMapper mapper = JsonMapper.builder()
            .enable(SerializationFeature.INDENT_OUTPUT)
            .enable(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS)
            .build();

    @Autowired
    private MockMvc mvc;

    @Test
    @DisplayName("[NFR-DX] /v3/api-docs 응답이 frontend/openapi.json과 같다")
    void apiDocsMatchesCommittedSnapshot() throws Exception {
        String body =
                mvc.perform(get("/v3/api-docs")).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        String actual = mapper.writeValueAsString(mapper.readValue(body, Object.class)) + "\n";

        if (System.getProperty("updateOpenApi") != null) {
            Files.writeString(SNAPSHOT, actual, StandardCharsets.UTF_8);
        }

        assertThat(actual)
                .as("백엔드 API가 바뀌었다. -PupdateOpenApi로 frontend/openapi.json을 새로 쓰고 frontend에서 npm run gen:api를 돌린다")
                .isEqualTo(Files.readString(SNAPSHOT, StandardCharsets.UTF_8));
    }
}
