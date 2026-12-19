
package com.sahakarconnect.security;

import java.io.IOException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    private final JwtService jwtService;
    private final CustomUserDetailsService userDetailsService;

    public JwtAuthenticationFilter(
            JwtService jwtService,
            CustomUserDetailsService userDetailsService) {

        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
    }

    // Public authentication endpoints
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {

        String path = request.getServletPath();

        return "/api/users/login".equals(path)
                || "/api/users/register".equals(path);
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");

        // No token: let Spring Security handle authorization.
        if (authHeader == null || authHeader.isBlank()) {
            filterChain.doFilter(request, response);
            return;
        }

        // Validate Bearer header.
        if (!authHeader.regionMatches(
                true, 0, "Bearer ", 0, 7)) {

            sendUnauthorized(response, "Invalid Authorization header");
            return;
        }

        String jwt = authHeader.substring(7).trim();

        if (jwt.isEmpty()) {
            sendUnauthorized(response, "JWT token is empty");
            return;
        }

        try {

            // 1. Extract email from JWT.
            String email = jwtService.extractUsername(jwt);

            if (email == null || email.isBlank()) {
                sendUnauthorized(response, "JWT subject is missing");
                return;
            }

            // 2. Load the latest account from database.
            UserDetails userDetails =
                    userDetailsService.loadUserByUsername(email);

            // 3. Check account status.
            if (!userDetails.isEnabled()
                    || !userDetails.isAccountNonLocked()
                    || !userDetails.isAccountNonExpired()
                    || !userDetails.isCredentialsNonExpired()) {

                LOGGER.warn("Inactive or restricted account: {}", email);

                sendUnauthorized(
                        response,
                        "Your account is inactive or restricted"
                );
                return;
            }

            // 4. Validate JWT signature, expiry and username.
            if (!jwtService.isTokenValid(jwt, userDetails)) {

                LOGGER.warn("Invalid JWT for user: {}", email);

                sendUnauthorized(
                        response,
                        "JWT token is invalid or expired"
                );
                return;
            }

            // 5. Create authenticated user with database authorities.
            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(
                            userDetails,
                            null,
                            userDetails.getAuthorities()
                    );

            authentication.setDetails(
                    new WebAuthenticationDetailsSource()
                            .buildDetails(request)
            );

            SecurityContext context =
                    SecurityContextHolder.createEmptyContext();

            context.setAuthentication(authentication);

            SecurityContextHolder.setContext(context);

            LOGGER.debug(
                    "JWT authentication successful for: {}",
                    email
            );

        } catch (ExpiredJwtException ex) {

            LOGGER.warn("Expired JWT for {}", request.getRequestURI());

            sendUnauthorized(response, "JWT token has expired");
            return;

        } catch (UsernameNotFoundException ex) {

            LOGGER.warn("JWT user does not exist");

            sendUnauthorized(response, "JWT user does not exist");
            return;

        } catch (JwtException | IllegalArgumentException ex) {

            LOGGER.warn(
                    "JWT validation failed: {}",
                    ex.getMessage()
            );

            sendUnauthorized(
                    response,
                    "JWT signature or format is invalid"
            );
            return;

        } catch (Exception ex) {

            LOGGER.error("Unexpected JWT authentication error", ex);

            sendServerError(
                    response,
                    "Authentication service temporarily unavailable"
            );
            return;
        }

        // Continue only after successful authentication.
        filterChain.doFilter(request, response);
    }

    private void sendUnauthorized(
            HttpServletResponse response,
            String message) throws IOException {

        SecurityContextHolder.clearContext();

        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        response.getWriter().write(
                "{\"message\":\"" + message + "\"}"
        );
    }

    private void sendServerError(
            HttpServletResponse response,
            String message) throws IOException {

        SecurityContextHolder.clearContext();

        response.setStatus(
                HttpServletResponse.SC_INTERNAL_SERVER_ERROR
        );

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        response.getWriter().write(
                "{\"message\":\"" + message + "\"}"
        );
    }
}
