
package com.sahakarconnect.security;

import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

@Service
public class JwtService {

    private final SecretKey signingKey;
    private final long jwtExpiration;

    // =========================================
    // CONSTRUCTOR
    // =========================================

    public JwtService(
            @Value("${application.security.jwt.secret-key}")
            String secretKey,

            @Value("${application.security.jwt.expiration:86400000}")
            long jwtExpiration) {

        if (secretKey == null || secretKey.trim().isEmpty()) {
            throw new IllegalStateException(
                    "JWT secret key is not configured."
            );
        }

        if (jwtExpiration <= 0) {
            throw new IllegalStateException(
                    "JWT expiration must be greater than zero."
            );
        }

        try {

            byte[] keyBytes = Decoders.BASE64.decode(secretKey.trim());

            // HS256 requires a key of at least 256 bits.
            this.signingKey = Keys.hmacShaKeyFor(keyBytes);

        } catch (Exception ex) {

            throw new IllegalStateException(
                    "Invalid JWT secret key. "
                    + "Configure a valid Base64-encoded key "
                    + "containing at least 32 random bytes.",
                    ex
            );
        }

        this.jwtExpiration = jwtExpiration;
    }

    // =========================================
    // EXTRACT USERNAME
    // =========================================

    public String extractUsername(String token) {

        return extractClaim(token, Claims::getSubject);
    }

    // =========================================
    // EXTRACT SPECIFIC CLAIM
    // =========================================

    public <T> T extractClaim(
            String token,
            Function<Claims, T> claimsResolver) {

        Claims claims = extractAllClaims(token);

        return claimsResolver.apply(claims);
    }

    // =========================================
    // GENERATE JWT FROM USER DETAILS
    // =========================================

    public String generateToken(UserDetails userDetails) {

        return generateToken(new HashMap<>(), userDetails);
    }

    // =========================================
    // GENERATE JWT WITH EXTRA CLAIMS
    // =========================================

    public String generateToken(
            Map<String, Object> extraClaims,
            UserDetails userDetails) {

        if (userDetails == null) {
            throw new IllegalArgumentException(
                    "User details are required."
            );
        }

        return buildToken(
                extraClaims,
                userDetails.getUsername()
        );
    }

    // =========================================
    // GENERATE JWT USING EMAIL
    // =========================================

    /**
     * Kept for compatibility with the existing
     * UserController.generateToken(email) call.
     */
    public String generateToken(String email) {

        if (email == null || email.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Email is required to generate JWT."
            );
        }

        String normalizedEmail =
                email.trim().toLowerCase(Locale.ROOT);

        return buildToken(
                new HashMap<>(),
                normalizedEmail
        );
    }

    // =========================================
    // BUILD JWT TOKEN
    // =========================================

    private String buildToken(
            Map<String, Object> extraClaims,
            String subject) {

        if (subject == null || subject.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "JWT subject cannot be empty."
            );
        }

        Date issuedAt = new Date();

        Date expiration = new Date(
                issuedAt.getTime() + jwtExpiration
        );

        return Jwts.builder()

                .claims(extraClaims)

                .subject(subject)

                .issuedAt(issuedAt)

                .expiration(expiration)

                .signWith(signingKey, Jwts.SIG.HS256)

                .compact();
    }

    // =========================================
    // VALIDATE JWT
    // =========================================

    public boolean isTokenValid(
            String token,
            UserDetails userDetails) {

        if (token == null
                || token.trim().isEmpty()
                || userDetails == null) {

            return false;
        }

        String username = extractUsername(token);

        return username != null
                && username.equalsIgnoreCase(
                        userDetails.getUsername()
                )
                && !isTokenExpired(token);
    }

    // =========================================
    // CHECK TOKEN EXPIRATION
    // =========================================

    private boolean isTokenExpired(String token) {

        Date expiration =
                extractClaim(token, Claims::getExpiration);

        return expiration == null
                || !expiration.after(new Date());
    }

    // =========================================
    // EXTRACT ALL CLAIMS
    // =========================================

    /**
     * Signature verification happens here.
     * Invalid signature, malformed token and expired
     * token are rejected by the JJWT parser.
     */
    private Claims extractAllClaims(String token) {

        if (token == null || token.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "JWT token cannot be empty."
            );
        }

        return Jwts.parser()

                .verifyWith(signingKey)

                .build()

                .parseSignedClaims(token)

                .getPayload();
    }

}
