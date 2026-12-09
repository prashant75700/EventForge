package com.eventplatform.dto;

import com.eventplatform.entity.Organization;

import java.time.Instant;

/**
 * Public-safe organization profile returned in authentication and profile responses.
 */
public class OrganizationProfileDto {

    private Long id;
    private String name;
    private String email;
    private String phone;
    private String logoUrl;
    private String description;
    private Instant createdAt;

    public OrganizationProfileDto() {
    }

    public OrganizationProfileDto(
            Long id,
            String name,
            String email,
            String phone,
            String logoUrl,
            String description,
            Instant createdAt
    ) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.logoUrl = logoUrl;
        this.description = description;
        this.createdAt = createdAt;
    }

    public static OrganizationProfileDto from(Organization organization) {
        return new OrganizationProfileDto(
                organization.getId(),
                organization.getName(),
                organization.getEmail(),
                organization.getPhone(),
                organization.getLogoUrl(),
                organization.getDescription(),
                organization.getCreatedAt()
        );
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getLogoUrl() {
        return logoUrl;
    }

    public void setLogoUrl(String logoUrl) {
        this.logoUrl = logoUrl;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
