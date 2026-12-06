package dev.kormova.company;

import dev.kormova.common.ApiException;
import dev.kormova.common.Csv;
import dev.kormova.company.CompanyDtos.*;
import dev.kormova.insights.ResponsivenessService;
import dev.kormova.job.JobRepository;
import dev.kormova.job.JobSearchService;
import dev.kormova.job.JobStatus;
import dev.kormova.user.UserRepository;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

@Service
public class CompanyService {
    private final CompanyRepository companies;
    private final JobRepository jobs;
    private final UserRepository users;
    private final JobSearchService search;
    private final ResponsivenessService responsiveness;
    private final JdbcClient jdbc;

    public CompanyService(CompanyRepository companies, JobRepository jobs, UserRepository users, JobSearchService search,
                          ResponsivenessService responsiveness, JdbcClient jdbc) {
        this.companies = companies;
        this.jobs = jobs;
        this.users = users;
        this.search = search;
        this.responsiveness = responsiveness;
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public List<CompanySummary> list(String q) {
        return companies.findAll().stream()
                .filter(c -> q == null || q.isBlank() || c.getName().toLowerCase().contains(q.toLowerCase())
                        || c.getIndustry().toLowerCase().contains(q.toLowerCase()))
                .map(c -> new CompanySummary(c.getId(), c.getSlug(), c.getName(), c.getTagline(), c.getIndustry(),
                        c.getSizeRange(), c.getHeadquarters(), c.getBrandColor(), c.isVerified(),
                        jobs.countByCompanyIdAndStatus(c.getId(), JobStatus.PUBLISHED), responsiveness.forCompany(c.getId()).label()))
                .sorted(Comparator.comparing(CompanySummary::openJobs).reversed().thenComparing(CompanySummary::name))
                .toList();
    }

    @Transactional(readOnly = true)
    public CompanyDetail detail(String slug, Long candidateId) {
        var c = companies.findBySlug(slug).orElseThrow(() -> ApiException.notFound("Company"));
        var open = jobs.findByCompanyIdAndStatusOrderByPublishedAtDesc(c.getId(), JobStatus.PUBLISHED);
        var hires = jdbc.sql("select count(*) from applications a join jobs j on j.id = a.job_id where j.company_id = :c and a.stage = 'HIRED'")
                .param("c", c.getId()).query(Long.class).single();
        return toDetail(c, search.personalize(open, candidateId, Map.of()), hires);
    }

    private CompanyDetail toDetail(Company c, List<dev.kormova.job.JobDtos.JobCard> open, long hires) {
        return new CompanyDetail(c.getId(), c.getSlug(), c.getName(), c.getTagline(), c.getDescription(), c.getIndustry(),
                c.getSizeRange(), c.getWebsite(), c.getHeadquarters(), c.getFoundedYear(), c.getBrandColor(),
                Csv.split(c.getPerks()), c.isVerified(), open, responsiveness.forCompany(c.getId()), hires);
    }

    @Transactional(readOnly = true)
    public CompanyDetail mine(Long userId) {
        var c = companyOf(userId);
        return detail(c.getSlug(), null);
    }

    @Transactional
    public CompanyDetail update(Long userId, CompanyForm f) {
        var c = companyOf(userId);
        c.setName(f.name().trim());
        c.setTagline(f.tagline());
        c.setDescription(f.description());
        c.setIndustry(f.industry());
        c.setSizeRange(f.sizeRange());
        c.setWebsite(f.website() == null || f.website().isBlank() ? null : f.website());
        c.setHeadquarters(f.headquarters());
        c.setFoundedYear(f.foundedYear());
        if (f.brandColor() != null) c.setBrandColor(f.brandColor());
        c.setPerks(Csv.join(f.perks() == null ? List.of() : f.perks()));
        return detail(c.getSlug(), null);
    }

    private Company companyOf(Long userId) {
        var user = users.findById(userId).orElseThrow(() -> ApiException.notFound("User"));
        if (user.getCompany() == null) throw ApiException.forbidden("Your account is not linked to a company");
        return companies.findById(user.getCompany().getId()).orElseThrow(() -> ApiException.notFound("Company"));
    }
}
