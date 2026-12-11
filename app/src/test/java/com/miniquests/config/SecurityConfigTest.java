package com.miniquests.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SecurityConfigTest {

    private static final String CLIENT_ID = "mini-quests-local";

    private final SecurityConfig securityConfig = new SecurityConfig();

    @Test
    @DisplayName("Keycloak resource_access의 현재 클라이언트 역할을 권한으로 변환한다")
    void convertsRolesForConfiguredClient() {
        JwtAuthenticationConverter converter = securityConfig.jwtAuthenticationConverter(CLIENT_ID);
        Jwt jwt = jwtWithResourceAccess(Map.of(
                CLIENT_ID, Map.of("roles", List.of("QUEST_ADMIN", "QUEST_EDITOR")),
                "another-client", Map.of("roles", List.of("QUEST_ADMIN"))
        ));

        AbstractAuthenticationToken authentication = converter.convert(jwt);

        assertTrue(authentication.getAuthorities().contains(new SimpleGrantedAuthority("ROLE_QUEST_ADMIN")));
        assertTrue(authentication.getAuthorities().contains(new SimpleGrantedAuthority("ROLE_QUEST_EDITOR")));
        assertFalse(authentication.getAuthorities().contains(new SimpleGrantedAuthority("ROLE_ANOTHER_CLIENT")));
    }

    @Test
    @DisplayName("다른 클라이언트에만 부여된 역할은 권한으로 변환하지 않는다")
    void ignoresRolesForOtherClients() {
        JwtAuthenticationConverter converter = securityConfig.jwtAuthenticationConverter(CLIENT_ID);
        Jwt jwt = jwtWithResourceAccess(Map.of(
                "another-client", Map.of("roles", List.of("QUEST_ADMIN"))
        ));

        AbstractAuthenticationToken authentication = converter.convert(jwt);

        assertFalse(authentication.getAuthorities().contains(new SimpleGrantedAuthority("ROLE_QUEST_ADMIN")));
    }

    private Jwt jwtWithResourceAccess(Map<String, Object> resourceAccess) {
        Instant now = Instant.now();
        return Jwt.withTokenValue("test-token")
                .header("alg", "none")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(60))
                .claim("iss", "http://127.0.0.1:8080/realms/mini-quests")
                .subject("test-subject")
                .claim("resource_access", resourceAccess)
                .build();
    }
}
