package com.projectguard.service;

import com.projectguard.entity.User;
import com.projectguard.entity.enums.AuthProvider;
import com.projectguard.entity.enums.Role;
import com.projectguard.repository.UserRepository;
import com.projectguard.security.GoogleAuthenticationSuccessHandler;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class Item3AuthSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private GoogleAuthenticationSuccessHandler googleSuccessHandler;

    @Value("${jwt.secret}")
    private String configuredSecret;

    private String createdUsername;

    @AfterEach
    void cleanup() {
        if (createdUsername != null) {
            userRepository.findByUsername(createdUsername).ifPresent(userRepository::delete);
            createdUsername = null;
        }
    }

    @Test
    void inactiveUserRejectedOnLoginAlreadyIssuedJwtAndOAuthSuccess() throws Exception {
        String suffix = String.valueOf(System.currentTimeMillis());
        createdUsername = "test_item3_user_" + suffix;
        String email = createdUsername + "@test.projectguard.local";

        User user = new User();
        user.setUsername(createdUsername);
        user.setEmail(email);
        user.setName("Test Item3 User");
        user.setPassword(passwordEncoder.encode("StrongPass!123"));
        user.setRole(Role.STUDENT);
        user.setAuthProvider(AuthProvider.LOCAL);
        user.setIsActive(true);
        user = userRepository.save(user);

        // 1. Active user logs in and obtains JWT
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + createdUsername + "\",\"password\":\"StrongPass!123\"}"))
                .andExpect(status().isOk())
                .andReturn();

        String body = loginResult.getResponse().getContentAsString();
        String token = body.split("\"token\":\"")[1].split("\"")[0];

        // Role claim matches stored role
        assertEquals("STUDENT", jwtService.extractRole(token));

        // Works while active (passes JWT filter + role auth; 404 here only means profile not created yet)
        int activeStatus = mockMvc.perform(get("/api/assessments/skills")
                        .header("Authorization", "Bearer " + token))
                .andReturn()
                .getResponse()
                .getStatus();
        assertTrue(activeStatus != 401 && activeStatus != 403,
                "Active user JWT should pass auth filter, got " + activeStatus);

        // 2. Deactivate user in DB
        user.setIsActive(false);
        userRepository.save(user);

        // 3. Login must reject inactive account with 401/403
        int inactiveLoginStatus = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + createdUsername + "\",\"password\":\"StrongPass!123\"}"))
                .andReturn()
                .getResponse()
                .getStatus();
        assertTrue(inactiveLoginStatus == 401 || inactiveLoginStatus == 403,
                "Inactive user login must fail with 401 or 403, got " + inactiveLoginStatus);

        // 4. Already-issued JWT must immediately stop working once user is deactivated
        int staleTokenStatus = mockMvc.perform(get("/api/assessments/skills")
                        .header("Authorization", "Bearer " + token))
                .andReturn()
                .getResponse()
                .getStatus();
        assertTrue(staleTokenStatus == 401 || staleTokenStatus == 403,
                "Already-issued JWT must fail with 401 or 403 once user is deactivated, got " + staleTokenStatus);

        // 5. OAuth2 success handler must not issue a JWT for an inactive user
        DefaultOAuth2User oauthUser = new DefaultOAuth2User(
                List.of(new SimpleGrantedAuthority("ROLE_USER")),
                Map.of("sub", "google-sub-" + suffix, "email", email, "name", "Disabled OAuth User"),
                "email"
        );
        OAuth2AuthenticationToken authToken = new OAuth2AuthenticationToken(oauthUser, oauthUser.getAuthorities(), "google");
        MockHttpServletRequest oauthReq = new MockHttpServletRequest();
        MockHttpServletResponse oauthRes = new MockHttpServletResponse();

        googleSuccessHandler.onAuthenticationSuccess(oauthReq, oauthRes, authToken);
        String redirectedUrl = oauthRes.getRedirectedUrl();
        assertNotNull(redirectedUrl);
        assertFalse(redirectedUrl.contains("token="),
                "OAuth2 must never issue a token for an inactive account, got redirect: " + redirectedUrl);
        assertTrue(redirectedUrl.contains("account_disabled"),
                "OAuth2 should redirect disabled account with account_disabled error, got: " + redirectedUrl);
    }

    @Test
    void invalidTamperedAndExpiredTokensReturn401Not500() throws Exception {
        mockMvc.perform(get("/api/assessments/skills")
                        .header("Authorization", "Bearer malformed.jwt.value"))
                .andExpect(status().isUnauthorized());

        String validToken = jwtService.generateToken("nonexistent_user_check", "STUDENT");
        String tamperedToken = validToken.substring(0, validToken.length() - 4) + "abcd";
        mockMvc.perform(get("/api/assessments/skills")
                        .header("Authorization", "Bearer " + tamperedToken))
                .andExpect(status().isUnauthorized());

        String expiredToken = Jwts.builder()
                .setSubject("expired_user")
                .claim("role", "STUDENT")
                .setIssuedAt(new Date(System.currentTimeMillis() - 7200_000L))
                .setExpiration(new Date(System.currentTimeMillis() - 3600_000L))
                .signWith(Keys.hmacShaKeyFor(configuredSecret.getBytes(StandardCharsets.UTF_8)), SignatureAlgorithm.HS256)
                .compact();
        mockMvc.perform(get("/api/assessments/skills")
                        .header("Authorization", "Bearer " + expiredToken))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void jwtServiceRejectsMissingOrWeakSecretAtStartup() {
        JwtService weakJwtService = new JwtService();
        assertTrue(weakJwtService instanceof org.springframework.beans.factory.InitializingBean,
                "JwtService must validate secret strength on bean initialization");
        ReflectionTestUtils.setField(weakJwtService, "secretKey", "short-secret");
        assertThrows(IllegalStateException.class,
                () -> ((org.springframework.beans.factory.InitializingBean) weakJwtService).afterPropertiesSet());

        JwtService blankJwtService = new JwtService();
        ReflectionTestUtils.setField(blankJwtService, "secretKey", "   ");
        assertThrows(IllegalStateException.class,
                () -> ((org.springframework.beans.factory.InitializingBean) blankJwtService).afterPropertiesSet());
    }
}
