package com.miniquests.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class OpenApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("OpenAPI 문서에 내 정보 API의 응답 코드와 Bearer 인증이 표시된다")
    void documentsMyInfoApiAndBearerSecurity() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/users/me'].get.summary")
                        .value("내 정보 조회"))
                .andExpect(jsonPath("$.paths['/api/users/me'].get.responses['200']").exists())
                .andExpect(jsonPath("$.paths['/api/users/me'].get.responses['401']").exists())
                .andExpect(jsonPath("$.paths['/api/users/me'].get.responses['403']").exists())
                .andExpect(jsonPath("$.paths['/api/users/me'].get.security[0].bearerAuth").isArray());
    }

    @Test
    @DisplayName("OpenAPI 문서에 퀘스트 목록 페이지 크기의 기본값과 제한이 표시된다")
    void documentsPageSizeConstraintsForQuestLists() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/quests'].get.parameters[?(@.name == 'size')].schema.minimum")
                        .value(contains(1)))
                .andExpect(jsonPath("$.paths['/api/quests'].get.parameters[?(@.name == 'size')].schema.maximum")
                        .value(contains(100)))
                .andExpect(jsonPath("$.paths['/api/quests'].get.parameters[?(@.name == 'size')].schema['default']")
                        .value(contains(20)))
                .andExpect(jsonPath("$.paths['/api/admin/quests'].get.parameters[?(@.name == 'size')].schema.minimum")
                        .value(contains(1)))
                .andExpect(jsonPath("$.paths['/api/admin/quests'].get.parameters[?(@.name == 'size')].schema.maximum")
                        .value(contains(100)))
                .andExpect(jsonPath("$.paths['/api/admin/quests'].get.parameters[?(@.name == 'size')].schema['default']")
                        .value(contains(20)))
                .andExpect(jsonPath("$.paths['/api/quests/my'].get.parameters[?(@.name == 'size')].schema.minimum")
                        .value(contains(1)))
                .andExpect(jsonPath("$.paths['/api/quests/my'].get.parameters[?(@.name == 'size')].schema.maximum")
                        .value(contains(100)))
                .andExpect(jsonPath("$.paths['/api/quests/my'].get.parameters[?(@.name == 'size')].schema['default']")
                        .value(contains(20)));
    }
}
