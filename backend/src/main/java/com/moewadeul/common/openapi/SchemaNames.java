package com.moewadeul.common.openapi;

import com.fasterxml.jackson.databind.JavaType;
import io.swagger.v3.core.jackson.TypeNameResolver;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

// 스키마 이름에 패키지를 넣지 않는다. 패키지를 옮길 때마다 명세와 생성 타입이 바뀌기 때문이다.
// 최상위 클래스는 단순 이름, 중첩 클래스는 `AdminModerationReports.Member`처럼 바깥 클래스 이름을 앞에 붙인다.
// 중첩 레코드는 `Member`·`Image` 같은 이름이 여러 곳에 있어서 단순 이름만 쓰면 서로 다른 모양이 한 스키마로 합쳐진다.
// swagger-core의 ModelConverters는 프로세스에 하나라서 스프링 컨텍스트가 여러 개(테스트)여도 마지막 컨텍스트의 변환기가 이름을 짓는다.
// 그래서 이름을 받은 클래스를 컨텍스트가 아니라 JVM에 기억해 두어, 다른 클래스가 같은 이름을 받으면 바로 실패시키고 응답 필드 표시도 이 표로 클래스를 찾는다.
final class SchemaNames extends TypeNameResolver {

    private static final Map<String, Class<?>> CLASSES_BY_NAME = new ConcurrentHashMap<>();

    @Override
    public String nameForType(JavaType type, Set<Options> options) {
        String name = super.nameForType(type, options);
        if (!type.isPrimitive()
                && !type.isContainerType()
                && (!type.hasGenericTypes() || type.getRawClass().isRecord())) {
            register(name, type.getRawClass());
        }
        return name;
    }

    @Override
    protected String getNameOfClass(Class<?> cls) {
        StringBuilder name = new StringBuilder(cls.getSimpleName());
        for (Class<?> outer = cls.getEnclosingClass(); outer != null; outer = outer.getEnclosingClass()) {
            name.insert(0, outer.getSimpleName() + '.');
        }
        if (cls.isRecord()) {
            register(name.toString(), cls);
        }
        return name.toString();
    }

    Optional<Class<?>> classNamed(String schemaName) {
        return Optional.ofNullable(CLASSES_BY_NAME.get(schemaName));
    }

    void register(String name, Class<?> type) {
        Class<?> existing = CLASSES_BY_NAME.putIfAbsent(name, type);
        if (existing != null && existing != type) {
            throw new IllegalStateException("OpenAPI 스키마 이름 '%s'를 %s와 %s가 함께 쓴다. 한쪽에 @Schema(name = ...)을 붙인다."
                    .formatted(name, existing.getName(), type.getName()));
        }
    }
}
