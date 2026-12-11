package com.miniquests.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpHeaders;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(SecurityConfigIntegrationTest.JwtDecoderTestConfiguration.class)
class SecurityConfigIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("현재 Keycloak 클라이언트의 QUEST_ADMIN 역할은 관리자 API 접근을 허용한다")
    void allowsAdminApiWithRoleForConfiguredClient() throws Exception {
        mockMvc.perform(bearerRequest("admin-token"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("다른 클라이언트에만 부여된 QUEST_ADMIN 역할은 관리자 API 접근을 거부한다")
    void rejectsAdminApiWithRoleForAnotherClient() throws Exception {
        mockMvc.perform(bearerRequest("other-client-token"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("APP-009"))
                .andExpect(jsonPath("$.message").value("접근 권한이 없습니다."));
    }

    private MockHttpServletRequestBuilder bearerRequest(String token) {
        return get("/api/admin/quests")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class JwtDecoderTestConfiguration {

        private static final String OIDC_ISSUER = "http://127.0.0.1:8080/realms/mini-quests";

        @Bean
        @Primary
        JwtDecoder jwtDecoder(@Value("${app.security.keycloak.client-id}") String clientId) {
            return token -> {
                Map<String, Object> resourceAccess = switch (token) {
                    case "admin-token" -> Map.of(
                            clientId, Map.of("roles", List.of("QUEST_ADMIN"))
                    );
                    case "other-client-token" -> Map.of(
                            "another-client", Map.of("roles", List.of("QUEST_ADMIN"))
                    );
                    default -> Map.of();
                };

                Instant now = Instant.now();
                return Jwt.withTokenValue(token)
                        .header("alg", "none")
                        .issuedAt(now)
                        .expiresAt(now.plusSeconds(60))
                        .claim("iss", OIDC_ISSUER)
                        .subject("security-test-" + token)
                        .claim("resource_access", resourceAccess)
                        .build();
            };
        }
    }
}
