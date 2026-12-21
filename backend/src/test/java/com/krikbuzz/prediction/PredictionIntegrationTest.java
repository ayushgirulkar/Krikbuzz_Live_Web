package com.krikbuzz.prediction;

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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PredictionIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private MatchRepository matchRepository;

    @Autowired
    private BallRepository ballRepository;

    @Autowired
    private PredictionService predictionService;

    @Test
    void rejectsDoubleAndLatePredictionsAndScoresCorrectBucket() throws Exception {
        Match match = matchRepository.save(new Match("IND", "ENG", "Oval", 5, MatchStatus.LIVE));

        // Login as seeded fan
        MvcResult loginRes = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "fan@krikbuzz.local", "password": "Fan@123"}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        String fanToken = objectMapper.readTree(loginRes.getResponse().getContentAsString())
                .get("token").asText();

        // First prediction for over 0 (bucket 9-12) -> 201 Created
        String body = """
                {"innings": 1, "overNum": 0, "bucket": "9-12"}
                """;
        mockMvc.perform(post("/api/matches/" + match.getId() + "/predictions")
                        .header("Authorization", "Bearer " + fanToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.bucket").value("9-12"));

        // Duplicate prediction for same over -> 409 Conflict
        mockMvc.perform(post("/api/matches/" + match.getId() + "/predictions")
                        .header("Authorization", "Bearer " + fanToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"innings": 1, "overNum": 0, "bucket": "5-8"}
                                """))
                .andExpect(status().isConflict());

        // Add 6 legal balls in over 0 totaling 10 runs (bucket 9-12)
        int[] runs = {4, 1, 0, 2, 2, 1};
        for (int i = 0; i < runs.length; i++) {
            ballRepository.save(new Ball(
                    match.getId(), i + 1L, 1, 1, 0, i + 1,
                    "R. Sharma", "M. Wood", runs[i], 0, ExtraType.NONE, false, "test"
            ));
        }

        // Late prediction for already-started over 0 (by admin) -> 409 Conflict
        MvcResult adminLogin = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "admin@krikbuzz.local", "password": "Admin@123"}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        String adminToken = objectMapper.readTree(adminLogin.getResponse().getContentAsString())
                .get("token").asText();

        mockMvc.perform(post("/api/matches/" + match.getId() + "/predictions")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict());

        // Score completed over -> fan gets +10 points
        predictionService.scoreCompletedOver(match.getId(), 1, 1, 0);

        mockMvc.perform(get("/api/matches/" + match.getId() + "/leaderboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].points").value(10))
                .andExpect(jsonPath("$[0].correctPredictions").value(1));
    }
}
