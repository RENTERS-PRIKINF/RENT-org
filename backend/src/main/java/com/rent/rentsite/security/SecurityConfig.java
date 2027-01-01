package com.rent.rentsite.security;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;

    public SecurityConfig(JwtAuthFilter jwtAuthFilter) {
        this.jwtAuthFilter = jwtAuthFilter;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http)
        throws Exception {
        http.csrf(csrf -> csrf.disable())
            .sessionManagement(s ->
                s.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )
            .authorizeHttpRequests(a ->
                a
                    .requestMatchers("/api/auth/**")
                    .permitAll()
                    .requestMatchers(
                        "/swagger-ui/**",
                        "/v3/api-docs/**",
                        "/actuator/**"
                    )
                    .permitAll()
                    .requestMatchers(HttpMethod.POST, "/api/payments").hasAnyRole("LANDLORD", "TENANT")
                    .requestMatchers(HttpMethod.POST, "/api/flat-media").hasAnyRole("LANDLORD", "TENANT")
                    .requestMatchers(HttpMethod.POST, "/api/request-media").hasAnyRole("LANDLORD", "TENANT")
                    .requestMatchers(HttpMethod.POST, "/api/requests").hasAnyRole("LANDLORD", "TENANT")
                    .requestMatchers(HttpMethod.POST, "/api/rents/accept-invitation").hasRole("TENANT")
                    .requestMatchers(HttpMethod.POST, "/api/**").hasRole("LANDLORD")
                    .requestMatchers(HttpMethod.PUT, "/api/**").hasRole("LANDLORD")
                    .requestMatchers(HttpMethod.PATCH, "/api/**").hasRole("LANDLORD")
                    .requestMatchers(HttpMethod.DELETE, "/api/**").hasRole("LANDLORD")
                    .anyRequest()
                    .authenticated()
            )
            .exceptionHandling(e ->
                e
                    .authenticationEntryPoint((req, res, ex) -> {
                        res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                        res.setContentType("application/problem+json");
                        res.getWriter().write(
                            "{\"type\":\"about:blank\"," +
                                "\"title\":\"Unauthorized\",\"status\":401," +
                                "\"detail\":\"Требуется Bearer-токен\"}"
                        );
                    })
                    .accessDeniedHandler((req, res, ex) -> {
                        res.setStatus(HttpServletResponse.SC_FORBIDDEN);
                        res.setContentType("application/problem+json");
                        res.getWriter().write(
                            "{\"type\":\"about:blank\"," +
                                "\"title\":\"Forbidden\",\"status\":403," +
                                "\"detail\":\"Недостаточно прав\"}"
                        );
                    })
            )
            .addFilterBefore(
                jwtAuthFilter,
                UsernamePasswordAuthenticationFilter.class
            );
        return http.build();
    }
}
