package io.skilled.skilledit.identity.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.time.Duration;
import java.util.List;

import static io.skilled.skilledit.identity.service.AccessTokenService.CLAIM_ROLES;

/**
 * Stateless bearer-token security for the whole API. URL rules give the coarse role gates; finer rules
 * (course ownership, enrollment) are checked in the services, so there is no method security.
 */
@Configuration(proxyBeanMethods = false)
public class SecurityConfig {

    @Bean
    SecurityFilterChain apiSecurityFilterChain(HttpSecurity http, ProblemDetailSecurityHandlers problems) throws Exception {
        http
                // No cookies authenticate API calls (the refresh cookie only reaches /api/v1/auth), so no CSRF token
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(auth -> auth
                        // Infrastructure and docs
                        .requestMatchers("/error", "/swagger-ui.html", "/swagger-ui/**",
                                "/api-docs", "/api-docs.yaml", "/api-docs/**", "/actuator/health/**").permitAll()
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        // Sign-in
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/register", "/api/v1/auth/login",
                                "/api/v1/auth/google", "/api/v1/auth/refresh", "/api/v1/auth/logout").permitAll()
                        // Administration
                        .requestMatchers("/api/v1/admin/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/v1/category", "/api/v1/category/**").permitAll()
                        .requestMatchers("/api/v1/category", "/api/v1/category/**").hasRole("ADMIN")
                        // Authoring. upload-url must come before the public /courses/* rule below.
                        .requestMatchers(HttpMethod.GET, "/api/v1/courses/upload-url").hasRole("INSTRUCTOR")
                        .requestMatchers(HttpMethod.POST, "/api/v1/courses").hasRole("INSTRUCTOR")
                        // Public catalog; services hide what the caller may not see
                        .requestMatchers(HttpMethod.GET, "/api/v1/courses/*", "/api/v1/courses/*/sections").permitAll()
                        // Preview lessons play anonymously; CourseAccessPolicy decides per lesson
                        .requestMatchers(HttpMethod.GET, "/api/v1/lessons/*/hls/**").permitAll()
                        // Enrollment review (EnrollmentApprovalPolicy narrows it further)
                        .requestMatchers(HttpMethod.POST, "/api/v1/enrollments/*/revoke").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/v1/enrollments").hasAnyRole("ADMIN", "INSTRUCTOR")
                        .requestMatchers(HttpMethod.POST, "/api/v1/enrollments/*/approve", "/api/v1/enrollments/*/reject")
                        .hasAnyRole("ADMIN", "INSTRUCTOR")
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter()))
                        .authenticationEntryPoint(problems)
                        .accessDeniedHandler(problems))
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(problems)
                        .accessDeniedHandler(problems));
        return http.build();
    }

    /** The {@code roles} claim ({@code ["LEARNER", ...]}) becomes {@code ROLE_LEARNER}, ... authorities. */
    static JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter authorities = new JwtGrantedAuthoritiesConverter();
        authorities.setAuthoritiesClaimName(CLAIM_ROLES);
        authorities.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authorities);
        return converter;
    }

    /**
     * The React SPA calls the API from another origin and sends the refresh cookie, so credentials are allowed
     * and origins must be listed explicitly. Shaka Player only sends the bearer header to our .m3u8 playlists;
     * segment URLs are signed GCS URLs and never reach this API.
     */
    @Bean
    CorsConfigurationSource corsConfigurationSource(IdentityProperties properties) {
        CorsConfiguration cors = new CorsConfiguration();
        cors.setAllowedOrigins(properties.getCors().getAllowedOrigins().stream().filter(o -> !o.isBlank()).toList());
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept"));
        cors.setAllowCredentials(true);
        cors.setMaxAge(Duration.ofHours(1));
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", cors);
        return source;
    }
}
