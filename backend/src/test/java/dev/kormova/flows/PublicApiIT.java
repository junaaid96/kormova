package dev.kormova.flows;

import dev.kormova.support.IntegrationTest;
import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class PublicApiIT extends IntegrationTest {

    @Test
    void searchReturnsSeededJobsWithFacets() throws Exception {
        mvc.perform(get("/api/jobs").param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements", greaterThanOrEqualTo(30)))
                .andExpect(jsonPath("$.page.content", hasSize(5)))
                .andExpect(jsonPath("$.facets.category", not(empty())))
                .andExpect(jsonPath("$.facets.workMode", not(empty())));
    }

    @Test
    void filtersNarrowResults() throws Exception {
        mvc.perform(get("/api/jobs").param("mode", "REMOTE").param("size", "50"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.content[*].workMode", everyItem(is("REMOTE"))));
        mvc.perform(get("/api/jobs").param("q", "zzzz-no-such-role-zzzz"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.page.totalElements").value(0));
    }

    @Test
    void jobAndCompanyPagesResolveBySlug() throws Exception {
        var body = mvc.perform(get("/api/jobs/featured")).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String slug = com.jayway.jsonpath.JsonPath.read(body, "$[0].slug");
        String company = com.jayway.jsonpath.JsonPath.read(body, "$[0].company.slug");
        mvc.perform(get("/api/jobs/" + slug)).andExpect(status().isOk()).andExpect(jsonPath("$.slug").value(slug));
        mvc.perform(get("/api/jobs/" + slug + "/similar")).andExpect(status().isOk());
        mvc.perform(get("/api/companies/" + company)).andExpect(status().isOk()).andExpect(jsonPath("$.openJobs", not(empty())));
        mvc.perform(get("/api/jobs/no-such-job")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void metaInsightsSitemapAndOpenApi() throws Exception {
        mvc.perform(get("/api/meta/stats")).andExpect(status().isOk()).andExpect(jsonPath("$.companies").value(greaterThanOrEqualTo(8)));
        mvc.perform(get("/api/meta/taxonomy")).andExpect(status().isOk());
        mvc.perform(get("/api/insights/salaries")).andExpect(status().isOk())
                .andExpect(jsonPath("$.sampleSize", greaterThan(0))).andExpect(jsonPath("$.median", greaterThan(0)));
        mvc.perform(get("/api/seo/sitemap.xml")).andExpect(status().isOk()).andExpect(content().string(containsString("<urlset")));
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk()).andExpect(jsonPath("$.paths['/api/jobs']").exists());
        mvc.perform(get("/api/ai/status")).andExpect(status().isOk()).andExpect(jsonPath("$.chat").value(false));
    }
}
