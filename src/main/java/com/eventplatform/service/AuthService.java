package com.eventplatform.service;

import com.eventplatform.dto.AuthResponse;
import com.eventplatform.dto.LoginRequest;
import com.eventplatform.dto.OrganizationProfileDto;
import com.eventplatform.dto.ResendOtpRequest;
import com.eventplatform.dto.SignupRequest;
import com.eventplatform.dto.SignupResponse;
import com.eventplatform.dto.VerifyOtpRequest;
import com.eventplatform.entity.Organization;
import com.eventplatform.exception.DuplicateEmailException;
import com.eventplatform.exception.ResourceNotFoundException;
import com.eventplatform.repository.OrganizationRepository;
import com.eventplatform.security.JwtUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Business logic for organization signup, OTP email verification, and login.
 */
@Service
@Transactional
public class AuthService {

    private static final int OTP_EXPIRY_MINUTES = 10;
    private static final String BREVO_API_URL = "https://api.brevo.com/v3/smtp/email";

    private final OrganizationRepository organizationRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtUtils jwtUtils;
    private final RestClient restClient;
    private final String brevoApiKey;
    private final String senderEmail;
    private final String senderName;
    private final SecureRandom secureRandom = new SecureRandom();

    public AuthService(
            OrganizationRepository organizationRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtUtils jwtUtils,
            @Value("${brevo.api.key:}") String brevoApiKey,
            @Value("${brevo.sender.email:}") String senderEmail,
            @Value("${brevo.sender.name:EventForge}") String senderName
    ) {
        this.organizationRepository = organizationRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtUtils = jwtUtils;
        this.restClient = RestClient.create();
        this.brevoApiKey = brevoApiKey;
        this.senderEmail = senderEmail;
        this.senderName = senderName;
    }

    public SignupResponse signup(SignupRequest request) {
        String normalizedEmail = normalizeEmail(request.getEmail());

        if (organizationRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateEmailException("An organization with this email already exists");
        }

        Organization organization = new Organization(
                request.getName().trim(),
                normalizedEmail,
                trimToNull(request.getPhone()),
                passwordEncoder.encode(request.getPassword()),
                trimToNull(request.getLogoUrl()),
                trimToNull(request.getDescription())
        );
        organization.setEmailVerified(false);
        assignNewOtp(organization);

        Organization savedOrganization = organizationRepository.save(organization);
        sendOtpEmail(savedOrganization.getEmail(), savedOrganization.getName(), savedOrganization.getOtpCode());

        return new SignupResponse(
                "Account created. Please verify your email with the 6-digit OTP sent to " + savedOrganization.getEmail(),
                savedOrganization.getEmail(),
                false,
                OrganizationProfileDto.from(savedOrganization)
        );
    }

    public AuthResponse verifyOtp(VerifyOtpRequest request) {
        String normalizedEmail = normalizeEmail(request.getEmail());
        Organization organization = organizationRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Organization not found with email: " + normalizedEmail));

        if (organization.isEmailVerified()) {
            throw new IllegalArgumentException("Email is already verified. Please log in.");
        }

        if (organization.getOtpCode() == null || organization.getOtpExpiry() == null) {
            throw new IllegalArgumentException("No active verification code found. Please request a new OTP.");
        }

        if (LocalDateTime.now().isAfter(organization.getOtpExpiry())) {
            throw new IllegalArgumentException("Verification code has expired. Please request a new OTP.");
        }

        if (!organization.getOtpCode().equals(request.getOtp().trim())) {
            throw new IllegalArgumentException("Invalid verification code");
        }

        organization.setEmailVerified(true);
        organization.setOtpCode(null);
        organization.setOtpExpiry(null);

        Organization savedOrganization = organizationRepository.save(organization);
        String token = jwtUtils.generateToken(savedOrganization.getEmail());

        return new AuthResponse(token, OrganizationProfileDto.from(savedOrganization));
    }

    public Map<String, String> resendOtp(ResendOtpRequest request) {
        String normalizedEmail = normalizeEmail(request.getEmail());
        Organization organization = organizationRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Organization not found with email: " + normalizedEmail));

        if (organization.isEmailVerified()) {
            throw new IllegalArgumentException("Email is already verified");
        }

        assignNewOtp(organization);
        Organization savedOrganization = organizationRepository.save(organization);
        sendOtpEmail(savedOrganization.getEmail(), savedOrganization.getName(), savedOrganization.getOtpCode());

        return Map.of(
                "message", "A new 6-digit verification code has been sent to " + savedOrganization.getEmail(),
                "email", savedOrganization.getEmail()
        );
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = normalizeEmail(request.getEmail());

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedEmail, request.getPassword())
        );

        Organization organization = organizationRepository.findByEmailIgnoreCase(authentication.getName())
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));

        if (!organization.isEmailVerified()) {
            throw new AccessDeniedException("Please verify your email address before logging in");
        }

        String token = jwtUtils.generateToken(organization.getEmail());
        return new AuthResponse(token, OrganizationProfileDto.from(organization));
    }

    private void assignNewOtp(Organization organization) {
        String otp = String.format("%06d", secureRandom.nextInt(1_000_000));
        organization.setOtpCode(otp);
        organization.setOtpExpiry(LocalDateTime.now().plusMinutes(OTP_EXPIRY_MINUTES));
    }

    private void sendOtpEmail(String toEmail, String organizationName, String otpCode) {
        if (brevoApiKey == null || brevoApiKey.isBlank() || senderEmail == null || senderEmail.isBlank()) {
            throw new IllegalStateException("Email service is not configured. Set BREVO_API_KEY and BREVO_SENDER_EMAIL.");
        }

        String htmlBody = """
                <div style="font-family: Arial, sans-serif; background:#FAF7F0; padding:24px; color:#1C1917;">
                  <div style="max-width:480px; margin:0 auto; background:#FFFFFF; border:1px solid #E5DFD3; border-radius:12px; padding:28px;">
                    <h2 style="color:#064E3B; margin-top:0;">EventForge Email Verification</h2>
                    <p>Hello <strong>%s</strong>,</p>
                    <p>Use the 6-digit verification code below to verify your organizer account:</p>
                    <div style="background:#FAF7F0; border:1px dashed #064E3B; border-radius:8px; padding:14px; text-align:center; font-size:28px; font-weight:700; letter-spacing:6px; color:#064E3B; margin:20px 0;">
                      %s
                    </div>
                    <p style="font-size:13px; color:#57534E;">This code expires in %d minutes. If you didn't request this account, please ignore this email.</p>
                  </div>
                </div>
                """.formatted(organizationName, otpCode, OTP_EXPIRY_MINUTES);

        Map<String, Object> payload = Map.of(
                "sender", Map.of("name", senderName, "email", senderEmail),
                "to", List.of(Map.of("email", toEmail, "name", organizationName)),
                "subject", "EventForge — Your 6-Digit Email Verification Code",
                "htmlContent", htmlBody
        );

        postToBrevo(payload);
    }

    void postToBrevo(Map<String, Object> payload) {
        restClient.post()
                .uri(BREVO_API_URL)
                .header("api-key", brevoApiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .toBodilessEntity();
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}