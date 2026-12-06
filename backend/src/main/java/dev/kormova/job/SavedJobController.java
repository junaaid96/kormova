package dev.kormova.job;

import dev.kormova.ai.match.MatchService;
import dev.kormova.common.ApiException;
import dev.kormova.job.JobDtos.JobCard;
import dev.kormova.security.CurrentUser;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/candidate/saved-jobs")
@Tag(name = "Candidate: saved jobs")
public class SavedJobController {
    private final SavedJobRepository saved;
    private final JobRepository jobs;
    private final JobSearchService search;
    private final MatchService match;

    public SavedJobController(SavedJobRepository saved, JobRepository jobs, JobSearchService search, MatchService match) {
        this.saved = saved;
        this.jobs = jobs;
        this.search = search;
        this.match = match;
    }

    @GetMapping
    @Transactional(readOnly = true)
    List<JobCard> list(Authentication auth) {
        var userId = CurrentUser.require(auth);
        var list = saved.findForUser(userId).stream().map(SavedJob::getJob).toList();
        return search.personalize(list, userId, match.scores(userId, list));
    }

    @PutMapping("/{jobId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    void save(@PathVariable Long jobId, Authentication auth) {
        var userId = CurrentUser.require(auth);
        if (!jobs.existsById(jobId)) throw ApiException.notFound("Job");
        if (!saved.existsById(new SavedJob.Key(userId, jobId))) saved.save(new SavedJob(userId, jobId));
    }

    @DeleteMapping("/{jobId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    void unsave(@PathVariable Long jobId, Authentication auth) {
        saved.deleteById(new SavedJob.Key(CurrentUser.require(auth), jobId));
    }
}
