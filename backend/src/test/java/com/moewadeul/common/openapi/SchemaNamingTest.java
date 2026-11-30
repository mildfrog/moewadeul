package com.moewadeul.common.openapi;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.type.TypeFactory;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.media.JsonSchema;
import io.swagger.v3.oas.models.media.Schema;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SchemaNamingTest {

    private final TypeFactory types = TypeFactory.defaultInstance();

    record Sample(
            String id,
            @Nullable String note,
            @Nullable Inner inner,
            @Nullable List<String> tags,
            Inner other) {

        record Inner(String value) {}
    }

    record Other(String id) {

        record Inner(int value) {}
    }

    @Test
    @DisplayName("[NFR-DX] 스키마 이름에 패키지가 없고 중첩 클래스는 바깥 클래스 이름이 앞에 붙는다")
    void namesDropPackageAndKeepEnclosingClass() {
        SchemaNames names = new SchemaNames();

        assertThat(names.nameForType(types.constructType(Sample.class))).isEqualTo("SchemaNamingTest.Sample");
        assertThat(names.nameForType(types.constructType(Sample.Inner.class)))
                .isEqualTo("SchemaNamingTest.Sample.Inner");
        assertThat(names.nameForType(types.constructType(Other.Inner.class))).isEqualTo("SchemaNamingTest.Other.Inner");
        assertThat(names.classNamed("SchemaNamingTest.Sample")).contains(Sample.class);
    }

    @Test
    @DisplayName("[NFR-DX] 서로 다른 클래스가 같은 스키마 이름을 받으면 실패한다")
    void duplicateNameFails() {
        SchemaNames names = new SchemaNames();
        names.register("DuplicateName", Sample.Inner.class);

        assertThatThrownBy(() -> names.register("DuplicateName", Other.Inner.class))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("DuplicateName");
    }

    @Test
    @DisplayName("[NFR-DX] @Nullable 필드는 필수로 두되 null을 허용하는 타입이 된다")
    @SuppressWarnings({"rawtypes", "unchecked"})
    void nullableFieldsAcceptNullButStayRequired() {
        SchemaNames names = new SchemaNames();
        names.register("NullableSample", Sample.class);
        Schema<?> schema = new Schema<>();
        Map<String, Schema> properties = new LinkedHashMap<>();
        properties.put("id", new JsonSchema().typesItem("string"));
        properties.put("note", new JsonSchema().typesItem("string"));
        properties.put("inner", new Schema<>().$ref("#/components/schemas/Inner"));
        properties.put("tags", new JsonSchema().typesItem("array"));
        properties.put("other", new Schema<>().$ref("#/components/schemas/Inner"));
        schema.setProperties(properties);
        OpenAPI openApi = new OpenAPI().components(new Components().addSchemas("NullableSample", schema));

        new ResponseRequiredFieldsCustomizer(names).customise(openApi);

        assertThat(schema.getRequired()).containsExactlyInAnyOrder("id", "note", "inner", "tags", "other");
        assertThat(properties.get("note").getTypes()).containsExactlyInAnyOrder("string", "null");
        assertThat(properties.get("tags").getTypes()).containsExactlyInAnyOrder("array", "null");
        assertThat(properties.get("inner").get$ref()).isNull();
        assertThat(properties.get("inner").getOneOf()).hasSize(2);
        assertThat(properties.get("id").getTypes()).containsExactly("string");
        assertThat(properties.get("other").get$ref()).isEqualTo("#/components/schemas/Inner");
    }
}
