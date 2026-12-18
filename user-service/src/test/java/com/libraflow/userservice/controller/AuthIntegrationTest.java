package com.libraflow.userservice.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.libraflow.userservice.repository.UserRepository;

import jakarta.validation.constraints.NotNull;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:users;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "JWT_SECRET=integration-test-secret-with-at-least-32-bytes",
        "USER_DB_USER=sa",
        "USER_DB_PASSWORD=test"
})
class AuthIntegrationTest {
    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired UserRepository users;

    @Test
    void registrationPersistsHashedPasswordAndProtectedProfileAcceptsIssuedToken() throws Exception {
        String email = "member-" + UUID.randomUUID() + "@example.com";
        String body = """
                {"fullName":"Test Member","email":"%s","password":"safe-password-123"}
                """.formatted(email);

        String response = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode auth = objectMapper.readTree(response);
        String token = auth.path("accessToken").asText();
        assertThat(token).isNotBlank();
        assertThat(auth.path("user").path("email").asText()).isEqualTo(email);
        assertThat(response).doesNotContain("passwordHash", "safe-password-123");
        assertThat(users.findByEmail(email)).get()
                .extracting(user -> user.getPasswordHash())
                .asString()
                .startsWith("$2a$")
                .isNotEqualTo("safe-password-123");

        mockMvc.perform(get("/api/users/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void duplicateEmailReturnsConflict() throws Exception {
        String email = "duplicate-" + UUID.randomUUID() + "@example.com";
        String body = """
                {"fullName":"Test Member","email":"%s","password":"safe-password-123"}
                """.formatted(email);
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict());
    }

    @Test
    void loginChecksPasswordAndUnauthenticatedProfileIsRejected() throws Exception {
        String email = "login-" + UUID.randomUUID() + "@example.com";
        String registration = """
                {"fullName":"Test Member","email":"%s","password":"safe-password-123"}
                """.formatted(email);
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(registration))
                .andExpect(status().isCreated());

        String wrongPassword = """
                {"email":"%s","password":"incorrect-password"}
                """.formatted(email);
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(wrongPassword))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/users/me")).andExpect(status().isUnauthorized());

        String correctPassword = """
                {"email":"%s","password":"safe-password-123"}
                """.formatted(email);
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(correctPassword))
                .andExpect(status().isOk());
    }

    @Test
    void invalidRegistrationIsRejected() throws Exception {
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"A\",\"email\":\"bad\",\"password\":\"short\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void prometheusMetricsEndpointIsExposedWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/actuator/prometheus"))
                .andExpect(status().isOk());
    }
}
