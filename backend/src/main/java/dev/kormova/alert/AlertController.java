package dev.kormova.alert;

import dev.kormova.common.ApiException;
import dev.kormova.job.*;
import dev.kormova.security.CurrentUser;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/candidate/alerts")
@Tag(name = "Candidate: job alerts")
public class AlertController {
    private final JobAlertRepository alerts;
    private final JobRepository jobs;

    public AlertController(JobAlertRepository alerts, JobRepository jobs) {
        this.alerts = alerts;
        this.jobs = jobs;
    }

    public record AlertForm(@NotBlank @Size(max = 120) String name, @Size(max = 200) String keywords, JobCategory category,
                            WorkMode workMode, ExperienceLevel experienceLevel, @Size(max = 120) String location,
                            @PositiveOrZero Integer minSalary, Boolean active) {
    }

    public record AlertView(Long id, String name, String keywords, JobCategory category, WorkMode workMode,
                            ExperienceLevel experienceLevel, String location, Integer minSalary, boolean active,
                            int matchCount, Instant lastMatchedAt, long currentMatches) {
    }

    @GetMapping
    @Transactional(readOnly = true)
    List<AlertView> list(Authentication auth) {
        var open = jobs.findByStatus(JobStatus.PUBLISHED).stream().filter(Job::isOpen).toList();
        return alerts.findByUserIdOrderByCreatedAtDesc(CurrentUser.require(auth)).stream()
                .map(a -> view(a, open.stream().filter(j -> JobAlertMatcher.matches(a, j)).count())).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    AlertView create(@Valid @RequestBody AlertForm form, Authentication auth) {
        var userId = CurrentUser.require(auth);
        if (alerts.findByUserIdOrderByCreatedAtDesc(userId).size() >= 10) throw ApiException.conflict("You can keep up to 10 alerts");
        var a = new JobAlert();
        a.setUserId(userId);
        apply(a, form);
        return view(alerts.save(a), 0);
    }

    @PutMapping("/{id}")
    @Transactional
    AlertView update(@PathVariable Long id, @Valid @RequestBody AlertForm form, Authentication auth) {
        var a = alerts.findByIdAndUserId(id, CurrentUser.require(auth)).orElseThrow(() -> ApiException.notFound("Alert"));
        apply(a, form);
        return view(a, 0);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    void delete(@PathVariable Long id, Authentication auth) {
        alerts.findByIdAndUserId(id, CurrentUser.require(auth)).ifPresent(alerts::delete);
    }

    private static void apply(JobAlert a, AlertForm f) {
        a.setName(f.name().trim());
        a.setKeywords(f.keywords());
        a.setCategory(f.category());
        a.setWorkMode(f.workMode());
        a.setExperienceLevel(f.experienceLevel());
        a.setLocation(f.location());
        a.setMinSalary(f.minSalary());
        if (f.active() != null) a.setActive(f.active());
    }

    private static AlertView view(JobAlert a, long current) {
        return new AlertView(a.getId(), a.getName(), a.getKeywords(), a.getCategory(), a.getWorkMode(), a.getExperienceLevel(),
                a.getLocation(), a.getMinSalary(), a.isActive(), a.getMatchCount(), a.getLastMatchedAt(), current);
    }
}
