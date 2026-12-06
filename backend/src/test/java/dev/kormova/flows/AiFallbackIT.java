package dev.kormova.flows;

import com.jayway.jsonpath.JsonPath;
import dev.kormova.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** With no LLM configured every AI feature must still answer, using its deterministic fallback. */
class AiFallbackIT extends IntegrationTest {

    private Integer anyJobId() throws Exception {
        var body = mvc.perform(get("/api/jobs/featured")).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$[0].id");
    }

    @Test
    void candidateToolsFallBackGracefully() throws Exception {
        var token = candidate();
        var jobId = anyJobId();
        mvc.perform(post("/api/ai/cover-letter").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jobId\":%d,\"tone\":\"professional\"}".formatted(jobId)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.text", not(emptyString())))
                .andExpect(jsonPath("$.source", not(startsWith("ai"))));
        mvc.perform(post("/api/ai/mock-interview").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jobId\":%d}".formatted(jobId)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.questions", hasSize(greaterThanOrEqualTo(3))));
        mvc.perform(post("/api/ai/skill-gap").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jobId\":%d}".formatted(jobId)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.readiness").isNumber());
        mvc.perform(get("/api/ai/match/{id}", jobId).param("explain", "true").header("Authorization", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.summary", not(emptyString())))
                .andExpect(jsonPath("$.match.factors", not(empty())));
    }

    @Test
    void employerWriterAndBiasCheckWork() throws Exception {
        var token = employer();
        mvc.perform(post("/api/ai/job-writer").header("Authorization", token).contentType(MediaType.APPLICATION_JSON).content("""
                        {"title":"Data Engineer","category":"DATA_AI","level":"MID","employmentType":"FULL_TIME",
                         "workMode":"HYBRID","location":"Dhaka","skills":["Python","SQL","Airflow"]}"""))
                .andExpect(status().isOk()).andExpect(jsonPath("$.description", not(emptyString())))
                .andExpect(jsonPath("$.inclusivity.score").isNumber());
        mvc.perform(post("/api/ai/bias-check").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"We want a young rockstar. He must be aggressive.\",\"salaryPublished\":false}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.issues", not(empty())));
    }

    @Test
    void aiEndpointsRequireTheRightRole() throws Exception {
        mvc.perform(post("/api/ai/cover-letter").header("Authorization", employer()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"jobId\":1}")).andExpect(status().isForbidden());
        mvc.perform(post("/api/ai/cover-letter").contentType(MediaType.APPLICATION_JSON).content("{\"jobId\":1}"))
                .andExpect(status().isUnauthorized());
    }
}
