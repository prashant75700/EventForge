package com.eventplatform.service;

import com.eventplatform.dto.AuthResponse;
import com.eventplatform.dto.LoginRequest;
import com.eventplatform.dto.ResendOtpRequest;
import com.eventplatform.dto.SignupRequest;
import com.eventplatform.dto.SignupResponse;
import com.eventplatform.dto.VerifyOtpRequest;
import com.eventplatform.entity.Organization;
import com.eventplatform.exception.DuplicateEmailException;
import com.eventplatform.repository.OrganizationRepository;
import com.eventplatform.security.JwtUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final String VALID_BASE64_SECRET = Base64.getEncoder()
            .encodeToString("super-secret-hmac-key-for-eventplatform-256-bits".getBytes(StandardCharsets.UTF_8));

    @Mock
    private OrganizationRepository organizationRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AuthenticationManager authenticationManager;

    private JwtUtils jwtUtils;
    private AuthService authService;
    private List<Map<String, Object>> brevoPayloads;

    @BeforeEach
    void setUp() {
        jwtUtils = new JwtUtils(VALID_BASE64_SECRET, 60_000L);
        brevoPayloads = new ArrayList<>();
        authService = new AuthService(
                organizationRepository,
                passwordEncoder,
                authenticationManager,
                jwtUtils,
                "test-brevo-key",
                "noreply@eventforge.test",
                "EventForge"
        ) {
            @Override
            void postToBrevo(Map<String, Object> payload) {
                brevoPayloads.add(payload);
            }
        };
    }

    @Test
    void signup_savesUnverifiedOrganizationGeneratesOtpAndSendsEmail() {
        SignupRequest request = new SignupRequest();
        request.setName("Heritage Stage");
        request.setEmail("Org@Example.com");
        request.setPassword("secret123");

        when(organizationRepository.existsByEmailIgnoreCase("org@example.com")).thenReturn(false);
        when(passwordEncoder.encode("secret123")).thenReturn("$2a$10$encoded");
        when(organizationRepository.save(any(Organization.class))).thenAnswer(inv -> {
            Organization org = inv.getArgument(0);
            org.setId(1L);
            return org;
        });

        SignupResponse response = authService.signup(request);

        assertFalse(response.isEmailVerified());
        assertEquals("org@example.com", response.getEmail());
        assertNotNull(response.getMessage());

        ArgumentCaptor<Organization> orgCaptor = ArgumentCaptor.forClass(Organization.class);
        verify(organizationRepository).save(orgCaptor.capture());
        Organization saved = orgCaptor.getValue();
        assertFalse(saved.isEmailVerified());
        assertNotNull(saved.getOtpCode());
        assertTrue(saved.getOtpCode().matches("^\\d{6}$"));
        assertNotNull(saved.getOtpExpiry());
        assertTrue(saved.getOtpExpiry().isAfter(LocalDateTime.now().plusMinutes(9)));

        assertEquals(1, brevoPayloads.size());
        String json = brevoPayloads.get(0).toString();
        assertTrue(json.contains("org@example.com"));
        assertTrue(json.contains(saved.getOtpCode()));
    }

    @Test
    void signup_throwsDuplicateEmailWhenAlreadyRegistered() {
        SignupRequest request = new SignupRequest();
        request.setName("Heritage Stage");
        request.setEmail("org@example.com");
        request.setPassword("secret123");

        when(organizationRepository.existsByEmailIgnoreCase("org@example.com")).thenReturn(true);

        assertThrows(DuplicateEmailException.class, () -> authService.signup(request));
    }

    @Test
    void verifyOtp_marksEmailVerifiedClearsOtpAndReturnsJwt() {
        Organization org = new Organization("Heritage Stage", "org@example.com", null, "hash", null, null);
        org.setId(1L);
        org.setEmailVerified(false);
        org.setOtpCode("123456");
        org.setOtpExpiry(LocalDateTime.now().plusMinutes(5));

        when(organizationRepository.findByEmailIgnoreCase("org@example.com")).thenReturn(Optional.of(org));
        when(organizationRepository.save(any(Organization.class))).thenAnswer(inv -> inv.getArgument(0));

        AuthResponse response = authService.verifyOtp(new VerifyOtpRequest("org@example.com", "123456"));

        assertNotNull(response.getToken());
        assertTrue(jwtUtils.validateToken(response.getToken()));
        assertEquals("org@example.com", jwtUtils.getEmailFromToken(response.getToken()));
        assertTrue(org.isEmailVerified());
        assertNull(org.getOtpCode());
        assertNull(org.getOtpExpiry());
    }

    @Test
    void verifyOtp_rejectsExpiredOrInvalidOtp() {
        Organization expiredOrg = new Organization("Heritage Stage", "org@example.com", null, "hash", null, null);
        expiredOrg.setEmailVerified(false);
        expiredOrg.setOtpCode("123456");
        expiredOrg.setOtpExpiry(LocalDateTime.now().minusMinutes(1));

        when(organizationRepository.findByEmailIgnoreCase("org@example.com")).thenReturn(Optional.of(expiredOrg));
        assertThrows(IllegalArgumentException.class,
                () -> authService.verifyOtp(new VerifyOtpRequest("org@example.com", "123456")));

        expiredOrg.setOtpExpiry(LocalDateTime.now().plusMinutes(5));
        assertThrows(IllegalArgumentException.class,
                () -> authService.verifyOtp(new VerifyOtpRequest("org@example.com", "654321")));
    }

    @Test
    void resendOtp_generatesFreshOtpAndSendsEmail() {
        Organization org = new Organization("Heritage Stage", "org@example.com", null, "hash", null, null);
        org.setEmailVerified(false);
        org.setOtpCode("111111");
        org.setOtpExpiry(LocalDateTime.now().minusMinutes(5));

        when(organizationRepository.findByEmailIgnoreCase("org@example.com")).thenReturn(Optional.of(org));
        when(organizationRepository.save(any(Organization.class))).thenAnswer(inv -> inv.getArgument(0));

        Map<String, String> result = authService.resendOtp(new ResendOtpRequest("org@example.com"));

        assertEquals("org@example.com", result.get("email"));
        assertTrue(org.getOtpCode().matches("^\\d{6}$"));
        assertTrue(org.getOtpExpiry().isAfter(LocalDateTime.now().plusMinutes(9)));
        assertEquals(1, brevoPayloads.size());
        String json = brevoPayloads.get(0).toString();
        assertTrue(json.contains("org@example.com"));
        assertTrue(json.contains(org.getOtpCode()));
    }

    @Test
    void login_rejectsUnverifiedAccountWithAccessDeniedAndAllowsVerifiedAccount() {
        Organization org = new Organization("Heritage Stage", "org@example.com", null, "hash", null, null);
        org.setId(1L);
        org.setEmailVerified(false);

        Authentication auth = new UsernamePasswordAuthenticationToken("org@example.com", "secret123");
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class))).thenReturn(auth);
        when(organizationRepository.findByEmailIgnoreCase("org@example.com")).thenReturn(Optional.of(org));

        LoginRequest request = new LoginRequest();
        request.setEmail("org@example.com");
        request.setPassword("secret123");

        AccessDeniedException ex = assertThrows(AccessDeniedException.class, () -> authService.login(request));
        assertEquals("Please verify your email address before logging in", ex.getMessage());

        org.setEmailVerified(true);

        AuthResponse response = authService.login(request);
        assertNotNull(response.getToken());
        assertTrue(jwtUtils.validateToken(response.getToken()));
        assertEquals("org@example.com", jwtUtils.getEmailFromToken(response.getToken()));
    }
}
