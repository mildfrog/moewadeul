package com.moewadeul.common.openapi;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.media.Schema;
import java.lang.reflect.RecordComponent;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.stereotype.Component;

// springdoc은 @NotNull 같은 검증 애노테이션이 있는 요청 필드만 required로 표시한다. 응답 레코드는 검증 애노테이션이 없어서
// 모든 필드가 선택으로 나오고, 이 문서로 만든 프론트 타입이 전부 `?`가 된다.
// 이 프로젝트의 응답 레코드는 값이 없을 수 있는 필드에 @JsonInclude(NON_NULL)을 붙여 응답에서 뺀다. 그 규칙을 문서로 옮긴다.
@Component
class ResponseRequiredFieldsCustomizer implements OpenApiCustomizer {

    @Override
    @SuppressWarnings("rawtypes")
    public void customise(OpenAPI openApi) {
        if (openApi.getComponents() == null || openApi.getComponents().getSchemas() == null) {
            return;
        }
        for (Map.Entry<String, Schema> entry :
                openApi.getComponents().getSchemas().entrySet()) {
            Class<?> type = recordClass(entry.getKey());
            if (type != null && !type.getSimpleName().endsWith("Request")) {
                markRequired(entry.getValue(), type);
            }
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
        }
        schema.setRequired(required.isEmpty() ? null : required);
    }

    private static boolean omitsNull(JsonInclude include) {
        return include != null && include.value() != JsonInclude.Include.ALWAYS;
    }

    private static Class<?> recordClass(String schemaName) {
        String name = schemaName;
        while (true) {
            try {
                Class<?> type = Class.forName(name, false, ResponseRequiredFieldsCustomizer.class.getClassLoader());
                return type.isRecord() ? type : null;
            } catch (ClassNotFoundException e) {
                int dot = name.lastIndexOf('.');
                if (dot < 0) {
                    return null;
                }
                name = name.substring(0, dot) + '$' + name.substring(dot + 1);
            }
        }
    }
}
