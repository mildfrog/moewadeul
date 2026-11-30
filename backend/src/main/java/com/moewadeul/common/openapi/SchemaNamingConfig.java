package com.moewadeul.common.openapi;

import io.swagger.v3.core.jackson.ModelResolver;
import org.springdoc.core.properties.SpringDocConfigProperties;
import org.springdoc.core.providers.ObjectMapperProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class SchemaNamingConfig {

    @Bean
    SchemaNames schemaNames() {
        return new SchemaNames();
    }

    // springdoc은 같은 클래스의 ModelConverter 빈이 있으면 기본 ModelResolver를 이 빈으로 바꿔 끼운다.
    @Bean
    ModelResolver schemaNamingModelResolver(
            ObjectMapperProvider mapperProvider, SchemaNames schemaNames, SpringDocConfigProperties properties) {
        return new ModelResolver(mapperProvider.jsonMapper(), schemaNames).openapi31(properties.isOpenapi31());
    }
}
