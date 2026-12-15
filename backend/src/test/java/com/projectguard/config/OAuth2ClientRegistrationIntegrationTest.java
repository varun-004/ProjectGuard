package com.projectguard.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class OAuth2ClientRegistrationIntegrationTest {

    @Autowired(required = false)
    private ClientRegistrationRepository clientRegistrationRepository;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void googleClientRegistrationBeanAndRedirectAreConfigured() throws Exception {
        assertNotNull(clientRegistrationRepository, "ClientRegistrationRepository bean should be auto-configured");

        ClientRegistration google = clientRegistrationRepository.findByRegistrationId("google");
        assertNotNull(google, "Google ClientRegistration should exist under spring.security.oauth2.client.registration.google");
        assertNotNull(google.getClientId());
        assertFalse(google.getClientId().isBlank(), "Google clientId must be bound from GOOGLE_CLIENT_ID");
        assertTrue(google.getScopes().containsAll(java.util.Set.of("openid", "profile", "email")));

        mockMvc.perform(get("/oauth2/authorization/google"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", startsWith("https://accounts.google.com/o/oauth2/v2/auth")));
    }
}

