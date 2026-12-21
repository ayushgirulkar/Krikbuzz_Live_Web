package com.krikbuzz.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.krikbuzz.match.Ball;
import com.krikbuzz.match.BallRepository;
import com.krikbuzz.match.ExtraType;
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

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AiMatchIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private MatchRepository matchRepository;

    @Autowired
    private BallRepository ballRepository;

    @Test
    void refusesWhenNoMatchDataOrOutOfScopeAndAnswersFromFacts() throws Exception {
        Match emptyMatch = matchRepository.save(new Match("SL", "BAN", "Colombo", 5, MatchStatus.UPCOMING));

        MvcResult loginRes = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "fan@krikbuzz.local", "password": "Fan@123"}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        String fanToken = objectMapper.readTree(loginRes.getResponse().getContentAsString())
                .get("token").asText();

        // 1. No balls yet -> must refuse
        mockMvc.perform(post("/api/matches/" + emptyMatch.getId() + "/ai/ask")
                        .header("Authorization", "Bearer " + fanToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\": \"What is the score?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.refusal").value(true))
                .andExpect(jsonPath("$.answered").value(false));

        // Add ball data: 4 runs on ball 1
        ballRepository.save(new Ball(
                emptyMatch.getId(), 1L, 1, 1, 0, 1,
                "P. Nissanka", "T. Ahmed", 4, 0, ExtraType.NONE, false, "Cracking boundary!"
        ));

        // 2. Out-of-scope question (weather) -> must refuse
        mockMvc.perform(post("/api/matches/" + emptyMatch.getId() + "/ai/ask")
                        .header("Authorization", "Bearer " + fanToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\": \"What is the weather forecast today?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.refusal").value(true))
                .andExpect(jsonPath("$.answered").value(false));

        // 3. Grounded factual question -> answers accurately
        mockMvc.perform(post("/api/matches/" + emptyMatch.getId() + "/ai/ask")
                        .header("Authorization", "Bearer " + fanToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\": \"What is the current score and run rate?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.refusal").value(false))
                .andExpect(jsonPath("$.answered").value(true));
    }

    @Test
    void llmClientFallsBackFromGeminiToGroq() {
        LlmClient stubClient = new LlmClient("gem-key", "gemini-2.0-flash", "groq-key", "llama-3.1-8b-instant", objectMapper) {
            @Override
            protected Optional<String> callGemini(String systemPrompt, String userPrompt) {
                return Optional.empty(); // simulate Gemini outage
            }

            @Override
            protected Optional<String> callGroq(String systemPrompt, String userPrompt) {
                return Optional.of("Groq backup reply");
            }
        };

        Optional<LlmClient.LlmResult> result = stubClient.generate("sys", "user");
        assertTrue(result.isPresent());
        assertEquals("groq", result.get().provider());
        assertEquals("Groq backup reply", result.get().text());
    }
}
