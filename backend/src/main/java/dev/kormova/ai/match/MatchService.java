package dev.kormova.ai.match;

import dev.kormova.ai.JobIndexService;
import dev.kormova.ai.SkillCatalog;
import dev.kormova.ai.match.MatchModels.*;
import dev.kormova.job.Job;
import dev.kormova.profile.CandidateProfile;
import dev.kormova.profile.CandidateProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/** Bridges persistence to the pure {@link MatchEngine}: builds snapshots, adds semantic similarity, batches scoring. */
@Service
public class MatchService {
    private final MatchEngine engine;
    private final CandidateProfileRepository profiles;
    private final JobIndexService index;
    private final SkillCatalog catalog;

    public MatchService(MatchEngine engine, CandidateProfileRepository profiles, JobIndexService index, SkillCatalog catalog) {
        this.engine = engine;
        this.profiles = profiles;
        this.index = index;
        this.catalog = catalog;
    }

    public CandidateSnapshot snapshot(CandidateProfile p) {
        var user = p.getUser();
        return new CandidateSnapshot(p.getId(), new HashSet<>(catalog.canonicalAll(p.skillList())), p.getYearsExperience(),
                p.getPreferredWorkMode(), p.getDesiredSalary(), p.getDesiredTitle(), user == null ? null : user.getHeadline());
    }

    public static JobSnapshot snapshot(Job j) {
        return new JobSnapshot(j.getId(), j.getTitle(), j.skillList(), j.getExperienceLevel(), j.getWorkMode(),
                j.getEmploymentType(), j.getSalaryMin(), j.getSalaryMax());
    }

    public static String profileText(CandidateProfile p) {
        var user = p.getUser();
        return String.join(". ", Objects.toString(p.getDesiredTitle(), ""), user == null ? "" : Objects.toString(user.getHeadline(), ""),
                "Skills: " + p.getSkills(), p.getYearsExperience() + " years of experience", Objects.toString(p.getSummary(), ""));
    }

    @Transactional(readOnly = true)
    public Optional<MatchResult> match(Long candidateId, Job job) {
        return profiles.findById(candidateId).map(p -> score(p, job));
    }

    public MatchResult score(CandidateProfile profile, Job job) {
        var sim = index.similarity("u" + profile.getId(), profileText(profile), List.of(job.getId())).get(job.getId());
        return engine.score(new MatchContext(snapshot(profile), snapshot(job), sim));
    }

    /** Match scores (0-100) of many jobs for one candidate; empty map when the user has no candidate profile. */
    @Transactional(readOnly = true)
    public Map<Long, Integer> scores(Long candidateId, Collection<Job> jobs) {
        var profile = profiles.findById(candidateId).orElse(null);
        if (profile == null || jobs.isEmpty()) return Map.of();
        var candidate = snapshot(profile);
        var sims = index.similarity("u" + profile.getId(), profileText(profile), jobs.stream().map(Job::getId).toList());
        var out = new HashMap<Long, Integer>();
        for (var job : jobs) out.put(job.getId(), engine.score(new MatchContext(candidate, snapshot(job), sims.get(job.getId()))).score());
        return out;
    }

    /** Scores one job against many candidate profiles (employer side: applicant ranking and talent discovery). */
    public Map<Long, MatchResult> rankCandidates(Job job, Collection<CandidateProfile> candidates) {
        var jobSnap = snapshot(job);
        var out = new LinkedHashMap<Long, MatchResult>();
        for (var p : candidates) {
            var sim = index.similarity("u" + p.getId(), profileText(p), List.of(job.getId())).get(job.getId());
            out.put(p.getId(), engine.score(new MatchContext(snapshot(p), jobSnap, sim)));
        }
        return out;
    }
}
