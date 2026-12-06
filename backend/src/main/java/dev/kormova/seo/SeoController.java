package dev.kormova.seo;

import dev.kormova.company.CompanyRepository;
import dev.kormova.config.AppProperties;
import dev.kormova.job.JobRepository;
import dev.kormova.job.JobStatus;
import org.springframework.http.MediaType;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.ZoneOffset;

/** XML sitemap of public job and company pages for search engines (job pages also carry JobPosting JSON-LD). */
@RestController
public class SeoController {
    private final JobRepository jobs;
    private final CompanyRepository companies;
    private final String siteUrl;

    public SeoController(JobRepository jobs, CompanyRepository companies, AppProperties props) {
        this.jobs = jobs;
        this.companies = companies;
        this.siteUrl = props.siteUrl().replaceAll("/$", "");
    }

    @GetMapping(value = "/api/seo/sitemap.xml", produces = MediaType.APPLICATION_XML_VALUE)
    @Transactional(readOnly = true)
    public String sitemap() {
        var sb = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">\n");
        for (var path : new String[]{"/", "/jobs", "/companies", "/salaries"}) url(sb, siteUrl + path, null);
        for (var j : jobs.findByStatus(JobStatus.PUBLISHED)) {
            url(sb, siteUrl + "/jobs/" + j.getSlug(), j.getUpdatedAt().atOffset(ZoneOffset.UTC).toLocalDate().toString());
        }
        for (var c : companies.findAll()) url(sb, siteUrl + "/companies/" + c.getSlug(), null);
        return sb.append("</urlset>\n").toString();
    }

    private static void url(StringBuilder sb, String loc, String lastmod) {
        sb.append("  <url><loc>").append(loc.replace("&", "&amp;")).append("</loc>");
        if (lastmod != null) sb.append("<lastmod>").append(lastmod).append("</lastmod>");
        sb.append("</url>\n");
    }
}
