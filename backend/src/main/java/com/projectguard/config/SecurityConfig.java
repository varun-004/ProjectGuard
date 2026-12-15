package com.projectguard.config;

import com.projectguard.security.ApiMonitoringFilter;
import com.projectguard.security.GoogleAuthenticationSuccessHandler;
import com.projectguard.security.JwtAuthenticationFilter;
import com.projectguard.service.GoogleOAuth2UserService;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Value("${app.frontend-url:http://localhost:5173}")
    private String frontendUrl;

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final ApiMonitoringFilter apiMonitoringFilter;
    private final GoogleOAuth2UserService googleOAuth2UserService;
    private final GoogleAuthenticationSuccessHandler googleSuccessHandler;

    public SecurityConfig(
            JwtAuthenticationFilter jwtAuthenticationFilter,
            ApiMonitoringFilter apiMonitoringFilter,
            GoogleOAuth2UserService googleOAuth2UserService,
            GoogleAuthenticationSuccessHandler googleSuccessHandler) {

        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.apiMonitoringFilter = apiMonitoringFilter;
        this.googleOAuth2UserService = googleOAuth2UserService;
        this.googleSuccessHandler = googleSuccessHandler;
    }

    @Bean
    public FilterRegistrationBean<ApiMonitoringFilter> apiMonitoringFilterRegistration(ApiMonitoringFilter filter) {
        FilterRegistrationBean<ApiMonitoringFilter> reg = new FilterRegistrationBean<>(filter);
        reg.setEnabled(false);
        return reg;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }

    @Bean
    public OAuth2UserService<
            org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest,
            OAuth2User> oauth2UserService() {
        return googleOAuth2UserService;
    }

    // CORS
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();

        Set<String> origins = new LinkedHashSet<>(List.of(
                "http://localhost:5173",
                "http://127.0.0.1:5173",
                "http://localhost:54827",
                "http://127.0.0.1:54827",
                "http://localhost:3000",
                "http://127.0.0.1:3000"
        ));
        if (frontendUrl != null && !frontendUrl.isBlank()) {
            origins.add(frontendUrl.trim().replaceAll("/+$", ""));
        }
        config.setAllowedOrigins(new ArrayList<>(origins));
        config.setAllowedMethods(
                List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
        );
        config.setAllowedHeaders(List.of("*"));
        config.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration("/**", config);

        return source;
    }

    // Security filter chain
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http)
            throws Exception {

        http
                .cors(cors ->
                        cors.configurationSource(corsConfigurationSource())
                )

                .csrf(csrf -> csrf.disable())

                .formLogin(form -> form.disable())

                .httpBasic(basic -> basic.disable())

                .sessionManagement(session ->
                        session.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                .authorizeHttpRequests(auth -> auth

                        // CORS preflight
                        .requestMatchers(
                                HttpMethod.OPTIONS,
                                "/**"
                        ).permitAll()

                        // Public authentication APIs
                        .requestMatchers(
                                "/api/auth/**"
                        ).permitAll()

                        // Health check endpoints
                        .requestMatchers(
                                "/api/health",
                                "/actuator/health"
                        ).permitAll()

                        // OAuth2
                        .requestMatchers(
                                "/oauth2/**"
                        ).permitAll()

                        .requestMatchers(
                                "/login/**"
                        ).permitAll()

                        // Swagger / OpenAPI
                        .requestMatchers(
                                "/swagger-ui/**",
                                "/swagger-ui.html",
                                "/v3/api-docs/**",
                                "/swagger-resources/**",
                                "/webjars/**"
                        ).permitAll()

                        // Uploaded profile photos
                        .requestMatchers(
                                "/uploads/**"
                        ).permitAll()

                        // Admin APIs
                        .requestMatchers(
                                "/api/admin/**"
                        ).hasRole("ADMIN")

                        // Student APIs
                        .requestMatchers(
                                "/api/student/**"
                        ).hasRole("STUDENT")

                        .requestMatchers(
                                "/api/students/**",
                                "/api/assessments/**",
                                "/api/recommendations/**",
                                "/api/learning-assistant/**"
                        ).hasRole("STUDENT")

                        // ML Dataset APIs
                        .requestMatchers(
                                "/api/ml-dataset/register",
                                "/api/ml-dataset/outcome/submit",
                                "/api/ml-dataset/outcome/my-submissions"
                        ).hasRole("STUDENT")

                        .requestMatchers(
                                "/api/ml-dataset/statistics",
                                "/api/ml-dataset"
                        ).hasAnyRole("STUDENT", "ADMIN")

                        .requestMatchers(
                                "/api/ml-dataset/**"
                        ).hasRole("ADMIN")

                        // ML Model APIs (Phase 10 & 12)
                        .requestMatchers(
                                "/api/ml-model/status",
                                "/api/ml-model/predict",
                                "/api/ml-model/predict/project/**",
                                "/api/ml-model/public-risk/status",
                                "/api/ml-model/public-risk/project/**"
                        ).hasAnyRole("STUDENT", "ADMIN")

                        .requestMatchers(
                                "/api/ml-model/**"
                        ).hasRole("ADMIN")

                        // Phase 11: Project Execution, Risk Analysis & Early Warnings
                        .requestMatchers(
                                "/api/projects/**",
                                "/api/milestones/**",
                                "/api/tasks/**",
                                "/api/risks/**",
                                "/api/early-warnings/**",
                                "/api/mitigation-actions/**"
                        ).hasAnyRole("STUDENT", "ADMIN")

                        // Phase 16: Team Collaboration
                        .requestMatchers(
                                "/api/teams/**"
                        ).hasAnyRole("STUDENT", "ADMIN")

                        // Phase 18: Quality & Defense (quality-audit + defense-prep under /api/projects/**)
                        .requestMatchers(
                                "/api/quality-checks/**",
                                "/api/viva-questions/**"
                        ).hasAnyRole("STUDENT", "ADMIN")

                        // Phase 20–24: Admin-only weight configs first, then Student/Admin workspace endpoints
                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/quality-evaluation/config",
                                "/api/readiness-reports/config"
                        ).hasRole("ADMIN")

                        .requestMatchers(
                                "/api/changes/**",
                                "/api/traceability/**",
                                "/api/quality-evaluation/**",
                                "/api/readiness-reports/**"
                        ).hasAnyRole("STUDENT", "ADMIN")

                        // Everything else requires authentication
                        .anyRequest().authenticated()
                )

                // Return 401 for unauthenticated API requests
                // instead of redirecting them to Google
                .exceptionHandling(ex ->
                        ex.defaultAuthenticationEntryPointFor(
                                new HttpStatusEntryPoint(
                                        HttpStatus.UNAUTHORIZED
                                ),
                                request ->
                                        request.getRequestURI()
                                                .startsWith("/api/")
                        )
                )

                // Google OAuth2
                .oauth2Login(oauth ->
                        oauth
                                .userInfoEndpoint(userInfo ->
                                        userInfo.userService(
                                                googleOAuth2UserService
                                        )
                                )
                                .successHandler(
                                        googleSuccessHandler
                                )
                                .failureHandler((request, response, exception) -> {
                                    String base = (frontendUrl != null && !frontendUrl.isBlank())
                                            ? frontendUrl.trim().replaceAll("/+$", "")
                                            : "http://localhost:5173";
                                    String reason = exception.getMessage() != null && exception.getMessage().toLowerCase().contains("disabled")
                                            ? "account_disabled"
                                            : "oauth_failed";
                                    response.sendRedirect(base + "/login?error=" + reason);
                                })
                )

                // JWT filter & API Monitoring filter (inside security context)
                .addFilterBefore(
                        jwtAuthenticationFilter,
                        UsernamePasswordAuthenticationFilter.class
                )
                .addFilterAfter(
                        apiMonitoringFilter,
                        JwtAuthenticationFilter.class
                );

        return http.build();
    }
}