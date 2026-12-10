package com.eventplatform.dto;

/**
 * Response payload returned upon signup prompting email OTP verification.
 */
public class SignupResponse {

    private String message;
    private String email;
    private boolean emailVerified;
    private OrganizationProfileDto organization;

    public SignupResponse() {
    }

    public SignupResponse(
            String message,
            String email,
            boolean emailVerified,
            OrganizationProfileDto organization
    ) {
        this.message = message;
        this.email = email;
        this.emailVerified = emailVerified;
        this.organization = organization;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public boolean isEmailVerified() {
        return emailVerified;
    }

    public void setEmailVerified(boolean emailVerified) {
        this.emailVerified = emailVerified;
    }

    public OrganizationProfileDto getOrganization() {
        return organization;
    }

    public void setOrganization(OrganizationProfileDto organization) {
        this.organization = organization;
    }
}
