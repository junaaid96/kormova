package dev.kormova.job;

import dev.kormova.job.JobDtos.*;
import dev.kormova.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/jobs")
@Tag(name = "Jobs (public)")
public class JobController {
    private final JobSearchService search;
    private final JobService jobs;
    private final JobRepository repo;

    public JobController(JobSearchService search, JobService jobs, JobRepository repo) {
        this.search = search;
        this.jobs = jobs;
        this.repo = repo;
    }

    private static Long candidate(Authentication auth) {
        return CurrentUser.hasRole(auth, "CANDIDATE") ? CurrentUser.id(auth).orElse(null) : null;
    }

    @GetMapping
    @Operation(summary = "Search published jobs (hybrid keyword + semantic) with facets; personalised for signed-in candidates")
    SearchResult search(@RequestParam(required = false) String q,
                        @RequestParam(required = false) List<JobCategory> category,
                        @RequestParam(required = false) List<EmploymentType> type,
                        @RequestParam(required = false) List<WorkMode> mode,
                        @RequestParam(required = false) List<ExperienceLevel> level,
                        @RequestParam(required = false) String location,
                        @RequestParam(required = false) Integer minSalary,
                        @RequestParam(required = false) String company,
                        @RequestParam(required = false) Integer postedWithin,
                        @RequestParam(required = false) String sort,
                        @RequestParam(defaultValue = "0") int page,
                        @RequestParam(defaultValue = "12") int size,
                        Authentication auth) {
        var query = new JobQuery(q, category, type, mode, level, location, minSalary, company, postedWithin, sort, page, size);
        return search.search(query, candidate(auth));
    }

    @GetMapping("/featured")
    List<JobCard> featured(Authentication auth) {
        return search.personalize(repo.findTop8ByStatusAndFeaturedTrueOrderByPublishedAtDesc(JobStatus.PUBLISHED), candidate(auth), Map.of());
    }

    @GetMapping("/{slug}")
    JobDetail detail(@PathVariable String slug, Authentication auth) {
        return jobs.detail(slug, CurrentUser.id(auth).orElse(null));
    }

    @GetMapping("/{slug}/similar")
    List<JobCard> similar(@PathVariable String slug, Authentication auth) {
        return search.personalize(jobs.similar(slug), candidate(auth), Map.of());
    }

    @PostMapping("/{slug}/report")
    @ResponseStatus(HttpStatus.ACCEPTED)
    void report(@PathVariable String slug, @Valid @RequestBody ReportRequest req, Authentication auth) {
        jobs.report(slug, CurrentUser.require(auth), req);
    }
}
