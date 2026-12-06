package dev.kormova.job;

import dev.kormova.application.ApplicationRepository;
import dev.kormova.application.ApplicationStage;
import dev.kormova.company.CompanyRepository;
import dev.kormova.user.Role;
import dev.kormova.user.UserRepository;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Reference data for forms and filters, plus headline numbers for the home page. */
@RestController
@RequestMapping("/api/meta")
@Tag(name = "Meta")
public class MetaController {
    private final JdbcClient jdbc;
    private final JobRepository jobs;
    private final CompanyRepository companies;
    private final UserRepository users;
    private final ApplicationRepository applications;

    public MetaController(JdbcClient jdbc, JobRepository jobs, CompanyRepository companies, UserRepository users, ApplicationRepository applications) {
        this.jdbc = jdbc;
        this.jobs = jobs;
        this.companies = companies;
        this.users = users;
        this.applications = applications;
    }

    public record Option(String value, String label, String icon, long count) {
    }

    public record Taxonomy(List<Option> categories, List<Option> employmentTypes, List<Option> workModes, List<Option> levels) {
    }

    public record Stats(long openJobs, long companies, long candidates, long hires) {
    }

    @GetMapping("/taxonomy")
    Taxonomy taxonomy() {
        Map<String, Long> counts = jdbc.sql("select category, count(*) n from jobs where status = 'PUBLISHED' group by category")
                .query((rs, i) -> Map.entry(rs.getString(1), rs.getLong(2))).list().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
        return new Taxonomy(
                Arrays.stream(JobCategory.values()).map(c -> new Option(c.name(), c.label(), c.icon(), counts.getOrDefault(c.name(), 0L))).toList(),
                Arrays.stream(EmploymentType.values()).map(t -> new Option(t.name(), t.label(), null, 0)).toList(),
                Arrays.stream(WorkMode.values()).map(m -> new Option(m.name(), m.label(), null, 0)).toList(),
                Arrays.stream(ExperienceLevel.values()).map(l -> new Option(l.name(), l.label(), null, 0)).toList());
    }

    @GetMapping("/stats")
    Stats stats() {
        var hires = applications.stageCounts().stream().filter(s -> s.getStage() == ApplicationStage.HIRED)
                .mapToLong(ApplicationRepository.StageCount::getTotal).sum();
        return new Stats(jobs.countByStatus(JobStatus.PUBLISHED), companies.count(), users.countByRole(Role.CANDIDATE), hires);
    }
}
