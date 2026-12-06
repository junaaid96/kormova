package dev.kormova.job;

import dev.kormova.job.JobDtos.*;
import dev.kormova.security.CurrentUser;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/employer/jobs")
@Tag(name = "Employer: jobs")
public class EmployerJobController {
    private final JobService jobs;

    public EmployerJobController(JobService jobs) {
        this.jobs = jobs;
    }

    @GetMapping
    List<EmployerJobRow> list(Authentication auth) {
        return jobs.listForEmployer(CurrentUser.require(auth));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    EmployerJobView create(@Valid @RequestBody JobForm form, Authentication auth) {
        return jobs.create(CurrentUser.require(auth), form);
    }

    @GetMapping("/{id}")
    EmployerJobView get(@PathVariable Long id, Authentication auth) {
        return jobs.get(CurrentUser.require(auth), id);
    }

    @PutMapping("/{id}")
    EmployerJobView update(@PathVariable Long id, @Valid @RequestBody JobForm form, Authentication auth) {
        return jobs.update(CurrentUser.require(auth), id, form);
    }

    @PostMapping("/{id}/{action:submit|reopen|close}")
    EmployerJobView action(@PathVariable Long id, @PathVariable String action, Authentication auth) {
        return jobs.changeStatus(CurrentUser.require(auth), id, action);
    }

    @PostMapping("/{id}/duplicate")
    @ResponseStatus(HttpStatus.CREATED)
    EmployerJobView duplicate(@PathVariable Long id, Authentication auth) {
        return jobs.duplicate(CurrentUser.require(auth), id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable Long id, Authentication auth) {
        jobs.delete(CurrentUser.require(auth), id);
    }
}
