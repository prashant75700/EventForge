package com.eventplatform.security;

import com.eventplatform.entity.Organization;
import com.eventplatform.repository.OrganizationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserDetailsServiceImplTest {

    @Mock
    private OrganizationRepository organizationRepository;

    @InjectMocks
    private UserDetailsServiceImpl userDetailsService;

    @Test
    void loadUserByUsername_loadsOrganizationByEmail() {
        Organization org = new Organization(
                "EventForge",
                "admin@eventforge.io",
                "555-0100",
                "$2a$10$hash",
                "https://example.com/logo.png",
                "Description"
        );
        org.setId(42L);
        when(organizationRepository.findByEmailIgnoreCase("admin@eventforge.io"))
                .thenReturn(Optional.of(org));

        UserDetails result = userDetailsService.loadUserByUsername("  admin@eventforge.io ");

        assertThat(result).isInstanceOf(OrganizationUserDetails.class);
        assertThat(result.getUsername()).isEqualTo("admin@eventforge.io");
        assertThat(result.getPassword()).isEqualTo("$2a$10$hash");
        assertThat(((OrganizationUserDetails) result).getId()).isEqualTo(42L);
    }

    @Test
    void loadUserByUsername_throwsWhenMissingOrBlank() {
        when(organizationRepository.findByEmailIgnoreCase("missing@eventforge.io"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> userDetailsService.loadUserByUsername("missing@eventforge.io"))
                .isInstanceOf(UsernameNotFoundException.class);
        assertThatThrownBy(() -> userDetailsService.loadUserByUsername(" "))
                .isInstanceOf(UsernameNotFoundException.class);
    }
}
