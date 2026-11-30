package com.moewadeul.common.openapi;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.media.JsonSchema;
import io.swagger.v3.oas.models.media.Schema;
import java.lang.reflect.RecordComponent;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.jspecify.annotations.Nullable;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.stereotype.Component;

// springdoc은 @NotNull 같은 검증 애노테이션이 있는 요청 필드만 required로 표시한다. 응답 레코드는 검증 애노테이션이 없어서
// 모든 필드가 선택으로 나오고, 이 문서로 만든 프론트 타입이 전부 `?`가 된다.
// 이 프로젝트의 응답 레코드는 값이 없을 수 있는 필드에 @JsonInclude(NON_NULL)을 붙여 응답에서 뺀다. 그 규칙을 문서로 옮긴다.
// null로 내려가는 필드는 JSpecify @Nullable로 표시하고, 문서에서는 필수이되 null을 허용하는 타입으로 둔다.
@Component
class ResponseRequiredFieldsCustomizer implements OpenApiCustomizer {

    private final SchemaNames schemaNames;

    ResponseRequiredFieldsCustomizer(SchemaNames schemaNames) {
        this.schemaNames = schemaNames;
    }

    @Override
    @SuppressWarnings("rawtypes")
    public void customise(OpenAPI openApi) {
        if (openApi.getComponents() == null || openApi.getComponents().getSchemas() == null) {
            return;
        }
        for (Map.Entry<String, Schema> entry :
                openApi.getComponents().getSchemas().entrySet()) {
            schemaNames
                    .classNamed(entry.getKey())
                    .filter(Class::isRecord)
                    .filter(type -> !type.getSimpleName().endsWith("Request"))
                    .ifPresent(type -> markRequired(entry.getValue(), type));
        }
    }

    private static void markRequired(Schema<?> schema, Class<?> type) {
        if (schema.getProperties() == null) {
            return;
        }
        boolean classOmitsNull = omitsNull(type.getAnnotation(JsonInclude.class));
        List<String> required = new ArrayList<>();
        for (RecordComponent component : type.getRecordComponents()) {
            if (!schema.getProperties().containsKey(component.getName())) {
                continue;
            }
            boolean omitsNull = classOmitsNull || omitsNull(component.getAnnotation(JsonInclude.class));
            if (component.getType().isPrimitive() || !omitsNull) {
                required.add(component.getName());
            }
            if (component.getAnnotatedType().isAnnotationPresent(Nullable.class)) {
                allowNull(schema.getProperties().get(component.getName()));
            }
        }
        schema.setRequired(required.isEmpty() ? null : required);
    }

    // OpenAPI 3.1은 null 허용을 `type: [.., "null"]`로, $ref에는 oneOf로 적는다.
    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void allowNull(Schema property) {
        if (property.get$ref() != null) {
            Schema ref = new Schema<>().$ref(property.get$ref());
            property.set$ref(null);
            property.setOneOf(List.of(ref, new JsonSchema().types(Set.of("null"))));
        } else if (property.getTypes() != null) {
            property.addType("null");
        }
    }

    private static boolean omitsNull(JsonInclude include) {
        return include != null && include.value() != JsonInclude.Include.ALWAYS;
    }
}
