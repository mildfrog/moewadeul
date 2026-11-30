package com.moewadeul.common.openapi;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.annotation.JsonInclude;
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

    record WithNote(
            String id,
            @JsonInclude(JsonInclude.Include.NON_NULL) String note,
            int count) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    record OmitsNulls(
            String name,
            @JsonInclude(JsonInclude.Include.ALWAYS) String always,
            int count) {}

    record ChangeRequest(String id, @Nullable String note) {}

    record Box<T>(T value) {}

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
    @DisplayName("[NFR-DX] 제네릭 레코드는 타입 인자가 붙은 스키마 이름으로 원래 클래스를 찾을 수 있다")
    void genericRecordIsFoundByItsInstantiationName() {
        SchemaNames names = new SchemaNames();

        String name = names.nameForType(types.constructParametricType(Box.class, Sample.class));

        assertThat(name).startsWith("SchemaNamingTest.Box").endsWith("Sample");
        assertThat(names.classNamed(name)).contains(Box.class);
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

    @Test
    @DisplayName("[NFR-DX] 필드에 붙은 @JsonInclude(NON_NULL)은 필수에서 빠지고 클래스에 붙은 것은 필드의 ALWAYS가 되돌린다")
    @SuppressWarnings({"rawtypes", "unchecked"})
    void jsonIncludeOnRecordFieldsDecidesRequired() {
        SchemaNames names = new SchemaNames();
        names.register("OptionalSample", WithNote.class);
        names.register("OmitsNullsSample", OmitsNulls.class);
        Schema<?> optional = new Schema<>();
        optional.setProperties(stringProperties("id", "note", "count"));
        Schema<?> omitsNulls = new Schema<>();
        omitsNulls.setProperties(stringProperties("name", "always", "count"));
        OpenAPI openApi = new OpenAPI()
                .components(new Components()
                        .addSchemas("OptionalSample", optional)
                        .addSchemas("OmitsNullsSample", omitsNulls));

        new ResponseRequiredFieldsCustomizer(names).customise(openApi);

        assertThat(optional.getRequired()).containsExactlyInAnyOrder("id", "count");
        assertThat(omitsNulls.getRequired()).containsExactlyInAnyOrder("always", "count");
    }

    @Test
    @DisplayName("[NFR-DX] 봉인 인터페이스의 하위 레코드는 allOf 안의 속성에 필수 표시를 단다")
    @SuppressWarnings({"rawtypes", "unchecked"})
    void variantSchemaKeepsPropertiesInsideAllOf() {
        SchemaNames names = new SchemaNames();
        names.register("VariantSample", Sample.class);
        Schema<?> inline = new Schema<>();
        inline.setProperties(stringProperties("id", "note", "inner", "tags", "other"));
        Schema<?> variant = new Schema<>()
                .addAllOfItem(new Schema<>().$ref("#/components/schemas/Parent"))
                .addAllOfItem(inline);
        OpenAPI openApi = new OpenAPI().components(new Components().addSchemas("VariantSample", variant));

        new ResponseRequiredFieldsCustomizer(names).customise(openApi);

        assertThat(inline.getRequired()).containsExactlyInAnyOrder("id", "note", "inner", "tags", "other");
    }

    @Test
    @DisplayName("[NFR-DX] 요청 레코드는 필수 여부를 건드리지 않고 @Nullable만 null 허용으로 옮긴다")
    @SuppressWarnings({"rawtypes", "unchecked"})
    void requestKeepsRequiredAndAcceptsNull() {
        SchemaNames names = new SchemaNames();
        names.register("ChangeRequest", ChangeRequest.class);
        Schema<?> schema = new Schema<>();
        Map<String, Schema> properties = stringProperties("id", "note");
        schema.setProperties(properties);
        schema.setRequired(List.of("id"));
        OpenAPI openApi = new OpenAPI().components(new Components().addSchemas("ChangeRequest", schema));

        new ResponseRequiredFieldsCustomizer(names).customise(openApi);

        assertThat(schema.getRequired()).containsExactly("id");
        assertThat(properties.get("note").getTypes()).containsExactlyInAnyOrder("string", "null");
        assertThat(properties.get("id").getTypes()).containsExactly("string");
    }

    @SuppressWarnings("rawtypes")
    private static Map<String, Schema> stringProperties(String... names) {
        Map<String, Schema> properties = new LinkedHashMap<>();
        for (String name : names) {
            properties.put(name, new JsonSchema().typesItem("string"));
        }
        return properties;
    }
}
