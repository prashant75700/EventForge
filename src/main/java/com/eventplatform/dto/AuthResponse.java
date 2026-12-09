package com.eventplatform.dto;

/**
 * Response payload returned upon successful signup or login.
 */
public class AuthResponse {

    private String token;
    private String tokenType = "Bearer";
    private OrganizationProfileDto organization;

    public AuthResponse() {
    }

    public AuthResponse(String token, OrganizationProfileDto organization) {
        this.token = token;
        this.tokenType = "Bearer";
        this.organization = organization;
    }

    public AuthResponse(String token, String tokenType, OrganizationProfileDto organization) {
        this.token = token;
        this.tokenType = tokenType;
        this.organization = organization;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getTokenType() {
        return tokenType;
    }

    public void setTokenType(String tokenType) {
        this.tokenType = tokenType;
    }

    public OrganizationProfileDto getOrganization() {
        return organization;
    }

    public void setOrganization(OrganizationProfileDto organization) {
        this.organization = organization;
    }
}
