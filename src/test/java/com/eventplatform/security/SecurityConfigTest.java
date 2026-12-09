package com.eventplatform.security;

import com.eventplatform.controller.HealthController;
import com.eventplatform.entity.Organization;
import com.eventplatform.repository.OrganizationRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {HealthController.class, SecurityConfigTest.TestEndpointsController.class})
@Import({
        SecurityConfig.class,
        AuthTokenFilter.class,
        JwtUtils.class,
        UserDetailsServiceImpl.class,
        SecurityConfigTest.TestEndpointsController.class
})
class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtUtils jwtUtils;

    @MockBean
    private OrganizationRepository organizationRepository;

    @TestConfiguration
    @RestController
    static class TestEndpointsController {
        @GetMapping("/api/auth/ping")
        public String authPing() {
            return "auth-ok";
        }

        @GetMapping("/api/public/ping")
        public String publicPing() {
            return "public-ok";
        }

        @GetMapping("/api/private/ping")
        public String privatePing() {
            return "private-ok";
        }
    }

    @Test
    void publicEndpointsAndHealth_arePermittedWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        mockMvc.perform(get("/api/auth/ping"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/public/ping"))
                .andExpect(status().isOk());
    }

    @Test
    void protectedEndpoint_requiresValidJwt() throws Exception {
        mockMvc.perform(get("/api/private/ping"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/private/ping")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer invalid.jwt.token"))
                .andExpect(status().isUnauthorized());

        Organization org = new Organization(
                "EventForge",
                "org@eventplatform.com",
                null,
                "$2a$10$hash",
                null,
                null
        );
        org.setId(1L);
        when(organizationRepository.findByEmailIgnoreCase("org@eventplatform.com"))
                .thenReturn(Optional.of(org));

        String token = jwtUtils.generateToken("org@eventplatform.com");

        mockMvc.perform(get("/api/private/ping")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void cors_allowsLocalhost5173AndBlocksUnknownOrigin() throws Exception {
        mockMvc.perform(options("/health")
                        .header(HttpHeaders.ORIGIN, "http://localhost:5173")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:5173"));

        mockMvc.perform(options("/health")
                        .header(HttpHeaders.ORIGIN, "http://unauthorized.example.com")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                .andExpect(status().isForbidden());
    }
}
