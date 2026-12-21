package com.krikbuzz.chat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.krikbuzz.match.Match;
import com.krikbuzz.match.MatchRepository;
import com.krikbuzz.match.MatchStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ChatIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private MatchRepository matchRepository;

    @Test
    void blocksAbuseWith422AndBlocksSixthMessageWith429() throws Exception {
        Match match = matchRepository.save(new Match("IND", "WI", "Eden Gardens", 5, MatchStatus.LIVE));

        // Signup dedicated user so rate-limit state is clean
        MvcResult signupRes = mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Chat Tester",
                                  "email": "chat.tester@krikbuzz.test",
                                  "password": "password123"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        String token = objectMapper.readTree(signupRes.getResponse().getContentAsString())
                .get("token").asText();

        String chatUrl = "/api/matches/" + match.getId() + "/chat";

        // Abusive message -> 422 Unprocessable Entity
        mockMvc.perform(post(chatUrl)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\": \"What an idiot shot!\"}"))
                .andExpect(status().isUnprocessableEntity());

        // First 5 clean messages -> 201 Created
        for (int i = 1; i <= 5; i++) {
            mockMvc.perform(post(chatUrl)
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"text\": \"Great ball #" + i + "!\"}"))
                    .andExpect(status().isCreated());
        }

        // 6th message within 60s -> 429 Too Many Requests
        mockMvc.perform(post(chatUrl)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\": \"Message number 6 should be blocked\"}"))
                .andExpect(status().isTooManyRequests());
    }
}
