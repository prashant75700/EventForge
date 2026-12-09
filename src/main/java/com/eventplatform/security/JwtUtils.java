package com.eventplatform.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.io.DecodingException;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import javax.crypto.SecretKey;
import java.util.Date;

/**
 * Utility component for creating and validating HMAC-signed JWTs using JJWT 0.12.x.
 */
@Component
public class JwtUtils {

    private static final Logger log = LoggerFactory.getLogger(JwtUtils.class);
    private static final int MIN_SECRET_BYTES = 32;

    private final SecretKey signingKey;
    private final long jwtExpirationMs;

    @Autowired
    public JwtUtils(
            @Value("${app.jwt.secret}") String jwtSecret,
            @Value("${app.jwt.expiration-ms:86400000}") long jwtExpirationMs
    ) {
        if (jwtExpirationMs <= 0) {
            throw new IllegalArgumentException("app.jwt.expiration-ms must be positive");
        }
        this.signingKey = buildSigningKey(jwtSecret);
        this.jwtExpirationMs = jwtExpirationMs;
    }

    private static SecretKey buildSigningKey(String base64Secret) {
        if (!StringUtils.hasText(base64Secret)) {
            throw new IllegalStateException("APP_JWT_SECRET must be configured");
        }
        try {
            byte[] keyBytes = Decoders.BASE64.decode(base64Secret.trim());
            if (keyBytes.length < MIN_SECRET_BYTES) {
                throw new IllegalStateException(
                        "APP_JWT_SECRET must decode to at least 32 bytes (256 bits)"
                );
            }
            return Keys.hmacShaKeyFor(keyBytes);
        } catch (DecodingException ex) {
            throw new IllegalStateException("APP_JWT_SECRET must be a valid Base64 string", ex);
        }
    }

    public String generateToken(UserDetails userDetails) {
        return generateToken(userDetails.getUsername());
    }

    public String generateToken(String email) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + jwtExpirationMs);

        return Jwts.builder()
                .subject(email)
                .issuedAt(now)
                .expiration(expiry)
                .signWith(signingKey)
                .compact();
    }

    public String getEmailFromToken(String token) {
        return parseClaims(token).getSubject();
    }

    public boolean validateToken(String token) {
        if (!StringUtils.hasText(token)) {
            return false;
        }
        try {
            parseClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException ex) {
            log.debug("Invalid JWT token: {}", ex.getMessage());
            return false;
        }
    }

    public boolean validateToken(String token, UserDetails userDetails) {
        if (!validateToken(token) || userDetails == null) {
            return false;
        }
        String subject = getEmailFromToken(token);
        return subject != null && subject.equalsIgnoreCase(userDetails.getUsername());
    }

    private Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
