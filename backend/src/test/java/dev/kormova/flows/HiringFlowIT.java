package dev.kormova.flows;

import com.jayway.jsonpath.JsonPath;
import dev.kormova.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.time.LocalDate;
import java.time.OffsetDateTime;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** End-to-end hiring story through the API: post → moderate → search → apply → pipeline → notify → message → interview. */
class HiringFlowIT extends IntegrationTest {

    private String register(String name, String email, String role, String company) throws Exception {
        var body = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                        {"fullName":"%s","email":"%s","password":"Secret123","role":"%s","companyName":%s}"""
                        .formatted(name, email, role, company == null ? "null" : "\"" + company + "\"")))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return "Bearer " + JsonPath.read(body, "$.token");
    }

    private String jobForm(String title) {
        return """
                {"title":"%s","summary":"Own our Kotlin payment services.",
                 "description":"You will design and run reliable payment APIs with a friendly, distributed team.",
                 "skills":["Kotlin","PostgreSQL","Kafka"],"category":"ENGINEERING","employmentType":"FULL_TIME",
                 "workMode":"REMOTE","level":"SENIOR","location":"Remote","salaryMin":3500,"salaryMax":5000,
                 "openings":1,"expiresAt":"%s","publish":true}""".formatted(title, LocalDate.now().plusDays(30));
    }

    @Test
    void unverifiedEmployerJobGoesThroughModerationThenHiring() throws Exception {
        var employer = register("Tania Akter", "tania.it@example.com", "EMPLOYER", "Bluewave Pay");
        var title = "Staff Kotlin Payments Engineer";

        var created = mvc.perform(post("/api/employer/jobs").header("Authorization", employer)
                        .contentType(MediaType.APPLICATION_JSON).content(jobForm(title)))
                .andExpect(status().is2xxSuccessful()).andExpect(jsonPath("$.status").value("PENDING_REVIEW"))
                .andReturn().getResponse().getContentAsString();
        Integer jobId = JsonPath.read(created, "$.id");
        String slug = JsonPath.read(created, "$.slug");

        mvc.perform(get("/api/jobs/" + slug)).andExpect(status().isNotFound());

        var admin = admin();
        mvc.perform(get("/api/admin/jobs/pending").header("Authorization", admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$[*].id", hasItem(jobId)));
        mvc.perform(post("/api/admin/jobs/{id}/approve", jobId).header("Authorization", admin)).andExpect(status().is2xxSuccessful());

        mvc.perform(get("/api/jobs").param("q", "Kotlin Payments")).andExpect(status().isOk())
                .andExpect(jsonPath("$.page.content[*].slug", hasItem(slug)));

        var candidate = register("Sabbir Hossain", "sabbir.it@example.com", "CANDIDATE", null);
        mvc.perform(put("/api/candidate/profile").header("Authorization", candidate).contentType(MediaType.APPLICATION_JSON).content("""
                        {"fullName":"Sabbir Hossain","headline":"Backend engineer","location":"Dhaka","yearsExperience":6,
                         "skills":["Kotlin","PostgreSQL","Spring Boot"],"preferredWorkMode":"REMOTE","openToWork":true,
                         "experiences":[],"educations":[]}"""))
                .andExpect(status().isOk()).andExpect(jsonPath("$.skills", hasItem("Kotlin")));

        mvc.perform(get("/api/ai/match/{id}", jobId).header("Authorization", candidate)).andExpect(status().isOk())
                .andExpect(jsonPath("$.match.score", greaterThan(40))).andExpect(jsonPath("$.match.matchedSkills", hasItem("Kotlin")));

        mvc.perform(put("/api/candidate/saved-jobs/{id}", jobId).header("Authorization", candidate)).andExpect(status().is2xxSuccessful());
        mvc.perform(get("/api/candidate/saved-jobs").header("Authorization", candidate))
                .andExpect(jsonPath("$[*].id", hasItem(jobId)));

        var applied = mvc.perform(post("/api/candidate/jobs/{id}/apply", jobId).header("Authorization", candidate)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"coverLetter\":\"I love payments.\"}"))
                .andExpect(status().is2xxSuccessful()).andExpect(jsonPath("$.stage").value("APPLIED"))
                .andReturn().getResponse().getContentAsString();
        Integer appId = JsonPath.read(applied, "$.id");
        mvc.perform(post("/api/candidate/jobs/{id}/apply", jobId).header("Authorization", candidate)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isConflict());

        mvc.perform(get("/api/employer/jobs/{id}/pipeline", jobId).header("Authorization", employer))
                .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1));
        // another employer can't see it
        mvc.perform(get("/api/employer/applications/{id}", appId).header("Authorization", employer()))
                .andExpect(status().is(anyOf(is(403), is(404))));

        mvc.perform(patch("/api/employer/applications/{id}/stage", appId).header("Authorization", employer)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"stage\":\"HIRED\"}"))
                .andExpect(status().isConflict());
        mvc.perform(patch("/api/employer/applications/{id}/stage", appId).header("Authorization", employer)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"stage\":\"SCREENING\",\"note\":\"Great profile\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.stage").value("SCREENING"))
                .andExpect(jsonPath("$.allowedMoves", hasItem("INTERVIEW")));

        mvc.perform(get("/api/notifications").header("Authorization", candidate)).andExpect(status().isOk())
                .andExpect(jsonPath("$.unread", greaterThan(0)));

        mvc.perform(get("/api/messages").header("Authorization", employer)).andExpect(jsonPath("$[*].applicationId", not(hasItem(appId))));
        mvc.perform(get("/api/messages").param("include", appId.toString()).header("Authorization", employer))
                .andExpect(jsonPath("$[*].applicationId", hasItem(appId)));
        mvc.perform(post("/api/messages/{id}", appId).header("Authorization", employer)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"body\":\"Hi Sabbir, are you free this week?\"}"))
                .andExpect(status().is2xxSuccessful());
        mvc.perform(get("/api/messages/{id}", appId).header("Authorization", candidate)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].body", containsString("free this week")));
        mvc.perform(get("/api/messages/{id}", appId).header("Authorization", candidate()))
                .andExpect(status().is(anyOf(is(403), is(404))));

        var interview = mvc.perform(post("/api/employer/interviews").header("Authorization", employer)
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"applicationId":%d,"title":"Technical interview","scheduledAt":"%s","durationMinutes":45,
                                 "mode":"VIDEO","location":"https://meet.example.com/abc"}""".formatted(appId, OffsetDateTime.now().plusDays(3))))
                .andExpect(status().is2xxSuccessful()).andReturn().getResponse().getContentAsString();
        Integer interviewId = JsonPath.read(interview, "$.id");
        mvc.perform(get("/api/candidate/interviews").header("Authorization", candidate))
                .andExpect(jsonPath("$[*].id", hasItem(interviewId)));
        mvc.perform(get("/api/interviews/{id}.ics", interviewId).header("Authorization", candidate))
                .andExpect(status().isOk()).andExpect(content().string(containsString("BEGIN:VCALENDAR")));

        mvc.perform(post("/api/candidate/applications/{id}/withdraw", appId).header("Authorization", candidate))
                .andExpect(status().isOk()).andExpect(jsonPath("$.stage").value("WITHDRAWN"));
        mvc.perform(post("/api/candidate/applications/{id}/withdraw", appId).header("Authorization", candidate))
                .andExpect(status().isConflict());
    }

    @Test
    void verifiedEmployerPublishesDirectly() throws Exception {
        mvc.perform(post("/api/employer/jobs").header("Authorization", employer())
                        .contentType(MediaType.APPLICATION_JSON).content(jobForm("Principal Platform Engineer")))
                .andExpect(status().is2xxSuccessful()).andExpect(jsonPath("$.status").value("PUBLISHED"));
    }

    @Test
    void jobValidationRejectsBadSalaryRange() throws Exception {
        var form = jobForm("Broken").replace("\"salaryMin\":3500", "\"salaryMin\":9000");
        mvc.perform(post("/api/employer/jobs").header("Authorization", employer())
                        .contentType(MediaType.APPLICATION_JSON).content(form))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void dashboardsAndAlerts() throws Exception {
        mvc.perform(get("/api/candidate/dashboard").header("Authorization", candidate())).andExpect(status().isOk());
        mvc.perform(get("/api/employer/analytics").header("Authorization", employer())).andExpect(status().isOk());
        mvc.perform(get("/api/admin/dashboard").header("Authorization", admin())).andExpect(status().isOk());
        mvc.perform(post("/api/candidate/alerts").header("Authorization", candidate()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Remote Java\",\"keywords\":\"java\",\"workMode\":\"REMOTE\",\"active\":true}"))
                .andExpect(status().is2xxSuccessful()).andExpect(jsonPath("$.currentMatches").isNumber());
    }
}
