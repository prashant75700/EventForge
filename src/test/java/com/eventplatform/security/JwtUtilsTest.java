package com.eventplatform.security;

import com.eventplatform.entity.Organization;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtUtilsTest {

    private static final String VALID_BASE64_SECRET = Base64.getEncoder()
            .encodeToString("super-secret-hmac-key-for-eventplatform-256-bits".getBytes(StandardCharsets.UTF_8));

    @Test
    void generateAndValidateToken_succeedsForValidSecret() {
        JwtUtils jwtUtils = new JwtUtils(VALID_BASE64_SECRET, 60_000L);
        Organization org = new Organization(
                "EventForge",
                "org@eventplatform.com",
                "+1234567890",
                "hashed-pw",
                null,
                "Test org"
        );
        OrganizationUserDetails userDetails = new OrganizationUserDetails(org);

        String token = jwtUtils.generateToken(userDetails);

        assertThat(token).isNotBlank();
        assertThat(jwtUtils.validateToken(token)).isTrue();
        assertThat(jwtUtils.validateToken(token, userDetails)).isTrue();
        assertThat(jwtUtils.getEmailFromToken(token)).isEqualTo("org@eventplatform.com");
    }

    @Test
    void validateToken_returnsFalseForTamperedOrBlankToken() {
        JwtUtils jwtUtils = new JwtUtils(VALID_BASE64_SECRET, 60_000L);
        String token = jwtUtils.generateToken("org@eventplatform.com");
        String tampered = token.substring(0, token.length() - 4) + "XXXX";

        assertThat(jwtUtils.validateToken(tampered)).isFalse();
        assertThat(jwtUtils.validateToken("")).isFalse();
        assertThat(jwtUtils.validateToken(null)).isFalse();
    }

    @Test
    void constructor_rejectsShortOrInvalidBase64Secrets() {
        String shortSecret = Base64.getEncoder().encodeToString("too-short".getBytes(StandardCharsets.UTF_8));

        assertThatThrownBy(() -> new JwtUtils(shortSecret, 60_000L))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> new JwtUtils("not-valid-base64!@#", 60_000L))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> new JwtUtils(" ", 60_000L))
                .isInstanceOf(IllegalStateException.class);
    }
}
