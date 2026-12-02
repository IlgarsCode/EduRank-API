package com.ilgarscode.edurank.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    private static final String STUDENT = "STUDENT";
    private static final String ADMIN = "ADMIN";

    private final JwtFilter jwtFilter;
    private final JsonErrorWriter errorWriter;

    public SecurityConfig(
            JwtFilter jwtFilter,
            JsonErrorWriter errorWriter
    ) {
        this.jwtFilter = jwtFilter;
        this.errorWriter = errorWriter;
    }

    @Bean
    public SecurityFilterChain filterChain(
            HttpSecurity http
    ) throws Exception {

        http
                // Stateless API with Bearer tokens in a header: CSRF is not applicable.
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)

                .sessionManagement(session ->
                        session.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((request, response, e) ->
                                errorWriter.write(request, response,
                                        HttpStatus.UNAUTHORIZED,
                                        "Autentifikasiya tələb olunur"))
                        .accessDeniedHandler((request, response, e) ->
                                errorWriter.write(request, response,
                                        HttpStatus.FORBIDDEN,
                                        "Bu əməliyyat üçün icazəniz yoxdur"))
                )

                .authorizeHttpRequests(auth -> auth

                        .requestMatchers(
                                "/api/auth/**",
                                "/api/students/register",
                                "/error",
                                "/swagger-ui.html",
                                "/swagger-ui/**",
                                "/v3/api-docs/**"
                        ).permitAll()

                        // Students need the list of majors to make their choices.
                        .requestMatchers(HttpMethod.GET, "/api/majors")
                        .hasAnyRole(STUDENT, ADMIN)

                        // The full user list is admin-only.
                        .requestMatchers(HttpMethod.GET, "/api/students")
                        .hasRole(ADMIN)

                        .requestMatchers(
                                "/api/questions/**",
                                "/api/majors/**",
                                "/api/admission/**",
                                "/api/admin/**",
                                "/api/exam-config/**"
                        ).hasRole(ADMIN)

                        .requestMatchers(
                                "/api/exam/**",
                                "/api/students/**",
                                "/api/stats"
                        ).hasAnyRole(STUDENT, ADMIN)

                        .anyRequest()
                        .authenticated()
                )

                .addFilterBefore(
                        jwtFilter,
                        UsernamePasswordAuthenticationFilter.class
                );

        return http.build();
    }

    /**
     * CORS is closed by default. Allow a frontend with e.g.
     * CORS_ALLOWED_ORIGINS=http://localhost:3000,https://my-app.example
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource(
            @Value("${app.cors.allowed-origins:}") String allowedOrigins
    ) {
        List<String> origins = Arrays.stream(allowedOrigins.split(","))
                .map(String::trim)
                .filter(origin -> !origin.isEmpty())
                .toList();

        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(origins);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type"));

        UrlBasedCorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", config);

        return source;
    }

    /**
     * JwtFilter is a @Component, so Spring Boot would also register it as a
     * plain servlet filter. It must only run inside the security chain.
     */
    @Bean
    public FilterRegistrationBean<JwtFilter> jwtFilterRegistration(
            JwtFilter filter
    ) {
        FilterRegistrationBean<JwtFilter> registration =
                new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
