package com.miniquests.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Mini Quests API")
                        .description("퀘스트 및 회원 기능을 제공하는 API입니다. " +
                                "인증이 필요한 API는 Bearer JWT를 사용합니다. " +
                                "관리자 API는 QUEST_ADMIN 역할이 필요합니다.")
                        .version("1.0.0"))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"))
                .components(new Components()
                        .addSecuritySchemes(
                                "bearerAuth", new SecurityScheme()
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")
                        )
                );
    }

    @Bean
    public OpenApiCustomizer pageableSizeParameterCustomizer(
            @Value("${spring.data.web.pageable.default-page-size}") int defaultPageSize,
            @Value("${spring.data.web.pageable.max-page-size}") int maxPageSize
    ) {
        return openApi -> {
            if (openApi.getPaths() == null) {
                return;
            }

            openApi.getPaths().values().stream()
                    .flatMap(pathItem -> pathItem.readOperations().stream())
                    .filter(operation -> operation.getParameters() != null)
                    .flatMap(operation -> operation.getParameters().stream())
                    .filter(parameter -> "size".equals(parameter.getName()))
                    .filter(parameter -> "query".equals(parameter.getIn()))
                    .forEach(parameter -> applyPageSizeConstraints(
                            parameter,
                            defaultPageSize,
                            maxPageSize
                    ));
        };
    }

    private void applyPageSizeConstraints(
            Parameter parameter,
            int defaultPageSize,
            int maxPageSize
    ) {
        IntegerSchema schema = new IntegerSchema();
        schema.setMinimum(BigDecimal.ONE);
        schema.setMaximum(BigDecimal.valueOf(maxPageSize));
        schema.setDefault(defaultPageSize);

        // application.properties의 Spring Data Pageable 기본값과 최대값을 OpenAPI에 반영합니다.
        parameter.setDescription(String.format(
                "페이지 크기 (기본값 %d, 최소 1, 최대 %d)",
                defaultPageSize,
                maxPageSize
        ));
        parameter.setSchema(schema);
    }
}
