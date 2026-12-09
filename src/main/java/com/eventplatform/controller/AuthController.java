package com.eventplatform.controller;

import com.eventplatform.dto.AuthResponse;
import com.eventplatform.dto.LoginRequest;
import com.eventplatform.dto.OrganizationProfileDto;
import com.eventplatform.dto.SignupRequest;
import com.eventplatform.entity.Organization;
import com.eventplatform.exception.DuplicateEmailException;
import com.eventplatform.repository.OrganizationRepository;
import com.eventplatform.security.JwtUtils;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller for organization signup and login endpoints.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final OrganizationRepository organizationRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtUtils jwtUtils;

    public AuthController(
            OrganizationRepository organizationRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtUtils jwtUtils
    ) {
        this.organizationRepository = organizationRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtUtils = jwtUtils;
    }

    @PostMapping("/signup")
    @Transactional
    public ResponseEntity<AuthResponse> signup(@Valid @RequestBody SignupRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();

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

        Organization savedOrganization = organizationRepository.save(organization);
        String token = jwtUtils.generateToken(savedOrganization.getEmail());

        AuthResponse response = new AuthResponse(
                token,
                OrganizationProfileDto.from(savedOrganization)
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/login")
    @Transactional(readOnly = true)
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedEmail, request.getPassword())
        );

        Organization organization = organizationRepository.findByEmailIgnoreCase(authentication.getName())
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));

        String token = jwtUtils.generateToken(organization.getEmail());

        AuthResponse response = new AuthResponse(
                token,
                OrganizationProfileDto.from(organization)
        );
        return ResponseEntity.ok(response);
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
