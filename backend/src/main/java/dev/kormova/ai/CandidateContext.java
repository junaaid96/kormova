package dev.kormova.ai;

import dev.kormova.ai.match.MatchModels.MatchResult;
import dev.kormova.ai.match.MatchService;
import dev.kormova.common.ApiException;
import dev.kormova.job.Job;
import dev.kormova.job.JobRepository;
import dev.kormova.profile.CandidateProfile;
import dev.kormova.profile.CandidateProfileRepository;
import dev.kormova.profile.Experience;
import dev.kormova.profile.ExperienceRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Loads what the career tools need about a candidate and a target job (DRY across AI features). */
@Component
public class CandidateContext {
    private final CandidateProfileRepository profiles;
    private final ExperienceRepository experiences;
    private final JobRepository jobs;
    private final MatchService match;

    public CandidateContext(CandidateProfileRepository profiles, ExperienceRepository experiences, JobRepository jobs, MatchService match) {
        this.profiles = profiles;
        this.experiences = experiences;
        this.jobs = jobs;
        this.match = match;
    }

    public record Context(CandidateProfile profile, List<Experience> experiences, Job job, MatchResult match) {
        public String name() {
            return profile.getUser().getFullName();
        }

        public String profileBrief() {
            var exp = experiences.stream().limit(3).map(e -> e.getTitle() + " at " + e.getCompany()).toList();
            return "Name: " + name() + "\nHeadline: " + profile.getUser().getHeadline() + "\nYears: " + profile.getYearsExperience()
                    + "\nSkills: " + profile.getSkills() + "\nRecent roles: " + String.join("; ", exp)
                    + "\nSummary: " + (profile.getSummary() == null ? "" : profile.getSummary());
        }

        public String jobBrief() {
            return job == null ? "" : "Job: " + job.getTitle() + " at " + job.getCompany().getName() + " (" + job.getExperienceLevel().label()
                    + ", " + job.getWorkMode().label() + ")\nSkills: " + job.getSkills() + "\nSummary: " + (job.getSummary() == null ? "" : job.getSummary());
        }
    }

    /** Short read-only transaction; everything the AI prompts need is initialised before it ends (no connection held during LLM calls). */
    @Transactional(readOnly = true)
    public Context load(Long candidateId, Long jobId) {
        var profile = profiles.findWithUserById(candidateId).orElseThrow(() -> ApiException.badRequest("Create your candidate profile first"));
        var job = jobId == null ? null : jobs.findWithCompanyById(jobId).orElseThrow(() -> ApiException.notFound("Job"));
        var result = job == null ? null : match.score(profile, job);
        return new Context(profile, experiences.findByUserIdOrderBySortOrderAsc(candidateId), job, result);
    }
}
