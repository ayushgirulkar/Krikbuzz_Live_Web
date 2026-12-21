package com.krikbuzz.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void healthEndpointReturnsUp() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void fanGets403OnSimulateWhileAdminIsAllowed() throws Exception {
        // Signup as a new Fan
        String signupBody = """
                {
                  "name": "Rohit Fan",
                  "email": "rohit.fan@krikbuzz.test",
                  "password": "password123"
                }
                """;
        MvcResult signupResult = mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(signupBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.role").value("FAN"))
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();

        String fanToken = objectMapper.readTree(signupResult.getResponse().getContentAsString())
                .get("token").asText();

        // Duplicate email rejected
        mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(signupBody))
                .andExpect(status().isConflict());

        // Unauthenticated simulate -> 401
        mockMvc.perform(post("/api/matches/1/simulate"))
                .andExpect(status().isUnauthorized());

        // Fan simulate -> 403
        mockMvc.perform(post("/api/matches/1/simulate")
                        .header("Authorization", "Bearer " + fanToken))
                .andExpect(status().isForbidden());

        // Admin login
        String adminLoginBody = """
                {
                  "email": "admin@krikbuzz.local",
                  "password": "Admin@123"
                }
                """;
        MvcResult adminResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(adminLoginBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.role").value("ADMIN"))
                .andReturn();

        String adminToken = objectMapper.readTree(adminResult.getResponse().getContentAsString())
                .get("token").asText();

        // Admin simulate -> 200
        mockMvc.perform(post("/api/matches/1/simulate")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
    }
}
