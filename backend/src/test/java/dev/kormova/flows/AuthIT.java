package dev.kormova.flows;

import dev.kormova.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AuthIT extends IntegrationTest {

    @Test
    void demoAccountsSignInForEveryRole() throws Exception {
        mvc.perform(get("/api/auth/me").header("Authorization", candidate())).andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("CANDIDATE"));
        mvc.perform(get("/api/auth/me").header("Authorization", employer())).andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("EMPLOYER")).andExpect(jsonPath("$.companyName").isNotEmpty());
        mvc.perform(get("/api/auth/me").header("Authorization", admin())).andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"));
    }

    @Test
    void registersCandidateAndRejectsDuplicates() throws Exception {
        var body = """
                {"fullName":"Rafi Ahmed","email":"rafi.it@example.com","password":"Secret123","role":"CANDIDATE"}""";
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.email").value("rafi.it@example.com"));
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict()).andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void adminCannotSelfRegister() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                        {"fullName":"Eve","email":"eve@example.com","password":"Secret123","role":"ADMIN"}"""))
                .andExpect(status().isForbidden());
    }

    @Test
    void validationErrorsAreProblemDetailsWithFieldErrors() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                        {"fullName":"","email":"not-an-email","password":"short","role":"CANDIDATE"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(content().string(allOf(containsString("email"), containsString("password"), containsString("fullName"))));
    }

    @Test
    void wrongPasswordIsUnauthorized() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                        {"email":"candidate@kormova.dev","password":"WrongPass1"}"""))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.title").isNotEmpty());
    }

    @Test
    void rolesAreEnforced() throws Exception {
        mvc.perform(get("/api/candidate/profile")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/employer/jobs").header("Authorization", candidate())).andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/dashboard").header("Authorization", employer())).andExpect(status().isForbidden());
        mvc.perform(get("/api/candidate/profile").header("Authorization", "Bearer not.a.jwt")).andExpect(status().isUnauthorized());
    }
}
