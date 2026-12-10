package com.miniquests.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authorization.AuthorityAuthorizationManager;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.authorization.AuthorizationManagers;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Map;

@Configuration
@EnableWebSecurity
public class SecurityConfig {
    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            AuthenticationEntryPoint authenticationEntryPoint,
            AccessDeniedHandler accessDeniedHandler,
            AuthorizationManager<RequestAuthorizationContext> userStatusAuthorizationManager,
            @Value("${app.security.keycloak.client-id}") String keycloakClientId
    ) {
        return http
                // Stateless JWT(Bearer) 인증이라 쿠키/세션을 쓰지 않으므로 CSRF 보호 불필요
                .csrf(AbstractHttpConfigurer::disable) // NOSONAR
                // 세션 사용 안함 (요청마다 토큰 검증)
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )
                // 모든 요청: 인증된 사용자만 접근
                // /api/admin/**: 인증된 사용자 & QUEST_ADMIN
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/")
                        .permitAll()
                        // swagger
                        .requestMatchers(
                                "/swagger-ui/**",
                                "/v3/api-docs/**",
                                "/swagger-resources/**",
                                "/swagger-ui.html",
                                "/webjars/**"
                        )
                        .permitAll()
                        // admin
                        .requestMatchers("/api/admin/**")
                        .access(
                                AuthorizationManagers.allOf(
                                        userStatusAuthorizationManager,
                                        AuthorityAuthorizationManager.hasRole("QUEST_ADMIN")
                                )
                        )
                        .anyRequest().access(userStatusAuthorizationManager)
                )
                // Authorization: Bearer <JWT> 사용, 검사
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt
                                .jwtAuthenticationConverter(jwtAuthenticationConverter(keycloakClientId)))
                        .authenticationEntryPoint(authenticationEntryPoint)
                )
                // 토큰 없이 제한된 접근하면 401 응답
                .exceptionHandling(exception -> exception
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler)
                )

                .build();
    }

    private JwtAuthenticationConverter jwtAuthenticationConverter(String clientId) {
        JwtGrantedAuthoritiesConverter scopeConverter = new JwtGrantedAuthoritiesConverter();
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();

        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            Collection<GrantedAuthority> authorities =
                    new ArrayList<>(scopeConverter.convert(jwt));

            Object resourceAccessClaim = jwt.getClaim("resource_access");
            if (!(resourceAccessClaim instanceof Map<?, ?> resourceAccess)) {
                return authorities;
            }

            Object clientClaim = resourceAccess.get(clientId);
            if (!(clientClaim instanceof Map<?, ?> client)) {
                return authorities;
            }

            Object rolesClaim = client.get("roles");
            if (rolesClaim instanceof Collection<?> roles) {
                roles.stream()
                        .filter(String.class::isInstance)
                        .map(String.class::cast)
                        .map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                        .forEach(authorities::add);
            }

            return authorities;
        });

        return converter;
    }
}
