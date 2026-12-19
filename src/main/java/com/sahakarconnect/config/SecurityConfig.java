
package com.sahakarconnect.config;

import java.util.List;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import com.sahakarconnect.security.JwtAuthenticationFilter;

import jakarta.servlet.http.HttpServletResponse;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    public SecurityConfig(
            JwtAuthenticationFilter jwtAuthenticationFilter) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
    }

    // ==========================================
    // JWT FILTER REGISTRATION
    // ==========================================

    @Bean
    public FilterRegistrationBean<JwtAuthenticationFilter>
            jwtFilterRegistration(JwtAuthenticationFilter filter) {

        FilterRegistrationBean<JwtAuthenticationFilter> registration =
                new FilterRegistrationBean<>(filter);

        registration.setEnabled(false);

        return registration;
    }

    // ==========================================
    // PASSWORD ENCODER
    // ==========================================

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // ==========================================
    // SECURITY FILTER CHAIN
    // ==========================================

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http) throws Exception {

        http
            .csrf(csrf -> csrf.disable())

            .cors(cors -> cors.configurationSource(
                    corsConfigurationSource()
            ))

            .sessionManagement(session -> session
                    .sessionCreationPolicy(
                            SessionCreationPolicy.STATELESS
                    )
            )

            // ======================================
            // ROLE-BASED AUTHORIZATION
            // ======================================

            .authorizeHttpRequests(auth -> auth

                // PUBLIC AUTHENTICATION
                .requestMatchers(
                        "/api/users/register",
                        "/api/users/login"
                ).permitAll()

                // PUBLIC OPTIONS / CORS
                .requestMatchers(
                        HttpMethod.OPTIONS,
                        "/**"
                ).permitAll()

                // PUBLIC SERVICE CATALOGUE
                .requestMatchers(
                        HttpMethod.GET,
                        "/api/services",
                        "/api/services/active"
                ).permitAll()

                // USER PROFILE
                .requestMatchers(
                        HttpMethod.GET,
                        "/api/users/profile"
                ).authenticated()

                .requestMatchers(
                        HttpMethod.PUT,
                        "/api/users/profile"
                ).authenticated()

                // ==================================
                // FEDERATION ADMIN - REVIEWS
                // ==================================

                .requestMatchers(
                        HttpMethod.GET,
                        "/api/reviews"
                ).hasRole("FEDERATION_ADMIN")

                // CUSTOMER - CREATE REVIEW
                .requestMatchers(
                        HttpMethod.POST,
                        "/api/reviews"
                ).hasRole("CUSTOMER")

                // WORKER / FEDERATION ADMIN - WORKER REVIEWS
                .requestMatchers(
                        HttpMethod.GET,
                        "/api/reviews/worker/**"
                ).hasAnyRole(
                        "WORKER",
                        "FEDERATION_ADMIN"
                )

                // ==================================
                // COMPLAINTS
                // ==================================

                // FEDERATION ADMIN - ALL COMPLAINTS
                .requestMatchers(
                        HttpMethod.GET,
                        "/api/complaints/admin/all"
                ).hasRole("FEDERATION_ADMIN")

                .requestMatchers(
                        HttpMethod.PATCH,
                        "/api/complaints/admin/**"
                ).hasRole("FEDERATION_ADMIN")

                // CUSTOMER - OWN COMPLAINTS
                .requestMatchers(
                        HttpMethod.GET,
                        "/api/complaints/my"
                ).hasRole("CUSTOMER")

                .requestMatchers(
                        HttpMethod.POST,
                        "/api/complaints"
                ).hasRole("CUSTOMER")

                // ==================================
                // BOOKINGS
                // ==================================

                // SOCIETY ADMIN - SOCIETY BOOKINGS
                .requestMatchers(
                        HttpMethod.GET,
                        "/api/bookings/society/me"
                ).hasRole("SOCIETY_ADMIN")

                // WORKER BOOKINGS
                .requestMatchers(
                        HttpMethod.GET,
                        "/api/bookings/worker/**"
                ).hasRole("WORKER")

                // CUSTOMER BOOKINGS
                .requestMatchers(
                        HttpMethod.GET,
                        "/api/bookings/customer/**"
                ).hasRole("CUSTOMER")

                .requestMatchers(
                        HttpMethod.POST,
                        "/api/bookings"
                ).hasRole("CUSTOMER")

                // FEDERATION ADMIN - ALL BOOKINGS
                .requestMatchers(
                        HttpMethod.GET,
                        "/api/bookings"
                ).hasRole("FEDERATION_ADMIN")

                // ==================================
                // SOCIETY MANAGEMENT
                // ==================================

                .requestMatchers(
                        HttpMethod.GET,
                        "/api/societies"
                ).hasAnyRole(
                        "FEDERATION_ADMIN",
                        "SOCIETY_ADMIN"
                )

                .requestMatchers(
                        HttpMethod.POST,
                        "/api/societies"
                ).hasRole("FEDERATION_ADMIN")

                .requestMatchers(
                        HttpMethod.PATCH,
                        "/api/societies/*/status"
                ).hasRole("FEDERATION_ADMIN")

                .requestMatchers(
                        HttpMethod.DELETE,
                        "/api/societies/**"
                ).hasRole("FEDERATION_ADMIN")

                // ==================================
                // WORKER MANAGEMENT
                // ==================================

                .requestMatchers(
                        HttpMethod.GET,
                        "/api/workers"
                ).hasAnyRole(
                        "FEDERATION_ADMIN",
                        "SOCIETY_ADMIN"
                )

                .requestMatchers(
                        HttpMethod.PATCH,
                        "/api/workers/*/verification"
                ).hasRole("FEDERATION_ADMIN")

                // ==================================
                // PAYMENTS
                // ==================================

                // CUSTOMER - MAKE PAYMENT
                .requestMatchers(
                        HttpMethod.POST,
                        "/api/payments/bookings/**"
                ).hasRole("CUSTOMER")

                // WORKER - VIEW EARNINGS
                .requestMatchers(
                        HttpMethod.GET,
                        "/api/payments/worker/**"
                ).hasRole("WORKER")

                // FEDERATION ADMIN - PENDING PAYMENTS
                .requestMatchers(
                        HttpMethod.GET,
                        "/api/payments/admin/**"
                ).hasRole("FEDERATION_ADMIN")

                // FEDERATION ADMIN - VERIFY PAYMENT
                .requestMatchers(
                        HttpMethod.PATCH,
                        "/api/payments/*/verify"
                ).hasRole("FEDERATION_ADMIN")

                // ==================================
                // FEDERATION ADMIN APIs
                // ==================================

                .requestMatchers(
                        "/api/federation/**"
                ).hasRole("FEDERATION_ADMIN")

                // ==================================
                // DEFAULT SECURITY
                // ==================================

                .anyRequest().authenticated()
            )

            // ======================================
            // EXCEPTION HANDLING
            // ======================================

            .exceptionHandling(exception -> exception

                // 401 UNAUTHORIZED
                .authenticationEntryPoint(
                    (request, response, ex) -> {

                        response.setStatus(
                                HttpServletResponse.SC_UNAUTHORIZED
                        );

                        response.setContentType("application/json");
                        response.setCharacterEncoding("UTF-8");

                        response.getWriter().write(
                            "{\"message\":\"Unauthorized. Please login first.\"}"
                        );
                    }
                )

                // 403 FORBIDDEN
                .accessDeniedHandler(
                    (request, response, ex) -> {

                        response.setStatus(
                                HttpServletResponse.SC_FORBIDDEN
                        );

                        response.setContentType("application/json");
                        response.setCharacterEncoding("UTF-8");

                        response.getWriter().write(
                            "{\"message\":\"Access denied. You do not have permission.\"}"
                        );
                    }
                )
            )

            // ======================================
            // JWT AUTHENTICATION FILTER
            // ======================================

            .addFilterBefore(
                    jwtAuthenticationFilter,
                    UsernamePasswordAuthenticationFilter.class
            );

        return http.build();
    }

    // ==========================================
    // CORS CONFIGURATION
    // ==========================================

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {

        CorsConfiguration configuration =
                new CorsConfiguration();

        configuration.setAllowedOrigins(List.of(
                "http://localhost:5173",
                "http://127.0.0.1:5173"
        ));

        configuration.setAllowedMethods(List.of(
                "GET",
                "POST",
                "PUT",
                "PATCH",
                "DELETE",
                "OPTIONS"
        ));

        configuration.setAllowedHeaders(List.of(
                "Authorization",
                "Content-Type",
                "Accept"
        ));

        configuration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration(
                "/**",
                configuration
        );

        return source;
    }
}
