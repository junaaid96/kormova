package dev.kormova.ai;

import dev.kormova.common.ApiException;
import dev.kormova.common.Csv;
import dev.kormova.job.Job;
import dev.kormova.job.JobRepository;
import dev.kormova.job.JobStatus;
import jakarta.validation.constraints.Size;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/**
 * Skill-gap analysis against one job or a target role across the live market: what you have, what's missing,
 * how much each skill is in demand, and a week-by-week learning plan with free resources.
 */
@Service
public class SkillGapService {
    private final AiGateway ai;
    private final CandidateContext contexts;
    private final SkillCatalog catalog;
    private final JobRepository jobs;

    public SkillGapService(AiGateway ai, CandidateContext contexts, SkillCatalog catalog, JobRepository jobs) {
        this.ai = ai;
        this.contexts = contexts;
        this.catalog = catalog;
        this.jobs = jobs;
    }

    public record Request(Long jobId, @Size(max = 120) String targetRole) {
    }

    public record SkillDemand(String skill, int demandPercent, boolean have, String group, String resourceTitle,
                              String resourceUrl, int weeks) {
    }

    public record PlanStep(int fromWeek, int toWeek, String skill, String resourceTitle, String resourceUrl, String goal) {
    }

    public record Report(String target, int marketSample, int readiness, List<SkillDemand> skills, List<String> strengths,
                         List<PlanStep> plan, int totalWeeks, String coachNote, String source) {
    }

    @Transactional(readOnly = true)
    public Report analyze(Long candidateId, Request req) {
        if (req.jobId() == null && (req.targetRole() == null || req.targetRole().isBlank())) {
            throw ApiException.badRequest("Choose a job or type a target role");
        }
        var ctx = contexts.load(candidateId, req.jobId());
        var have = new HashSet<>(catalog.canonicalAll(ctx.profile().skillList()));
        List<Job> market;
        String target;
        if (ctx.job() != null) {
            target = ctx.job().getTitle() + " at " + ctx.job().getCompany().getName();
            market = List.of(ctx.job());
        } else {
            target = req.targetRole().trim();
            var words = Arrays.stream(target.toLowerCase(Locale.ROOT).split("\\W+")).filter(w -> w.length() > 2).toList();
            market = jobs.findByStatus(JobStatus.PUBLISHED).stream()
                    .filter(j -> words.stream().anyMatch(w -> j.getTitle().toLowerCase(Locale.ROOT).contains(w)))
                    .toList();
            if (market.isEmpty()) throw ApiException.badRequest("No live jobs match \"" + target + "\" yet; try a broader role");
        }
        var counts = new LinkedHashMap<String, Integer>();
        for (var j : market) for (var s : catalog.canonicalAll(Csv.split(j.getSkills()))) counts.merge(s, 1, Integer::sum);
        var demand = counts.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(12)
                .map(e -> {
                    var info = catalog.find(e.getKey());
                    var credit = catalog.credit(e.getKey(), have);
                    return new SkillDemand(e.getKey(), (int) Math.round(100.0 * e.getValue() / market.size()), credit >= 1,
                            info.map(SkillCatalog.Skill::group).orElse("Other"),
                            info.map(SkillCatalog.Skill::resourceTitle).orElse("Search for a beginner course"),
                            info.map(SkillCatalog.Skill::resourceUrl).orElse("https://www.coursera.org/search?query=" + e.getKey().replace(' ', '+')),
                            Math.max(1, (int) Math.round(info.map(SkillCatalog.Skill::learnWeeks).orElse(3) * (credit > 0 ? 0.5 : 1.0))));
                }).toList();
        var totalDemand = demand.stream().mapToInt(SkillDemand::demandPercent).sum();
        var haveDemand = demand.stream().filter(SkillDemand::have).mapToInt(SkillDemand::demandPercent).sum();
        var readiness = totalDemand == 0 ? 100 : (int) Math.round(100.0 * haveDemand / totalDemand);
        var plan = new ArrayList<PlanStep>();
        var week = 1;
        for (var gap : demand.stream().filter(d -> !d.have()).limit(5).toList()) {
            plan.add(new PlanStep(week, week + gap.weeks() - 1, gap.skill(), gap.resourceTitle(), gap.resourceUrl(),
                    "Build a small project that uses " + gap.skill() + " and add it to your profile"));
            week += gap.weeks();
        }
        var strengths = demand.stream().filter(SkillDemand::have).map(SkillDemand::skill).limit(6).toList();
        var missing = demand.stream().filter(d -> !d.have()).map(SkillDemand::skill).toList();
        var coach = ai.text("You are a pragmatic career coach. In 3-4 sentences, give a personal, encouraging plan to close these gaps. No lists.",
                ctx.profileBrief() + "\nTarget: " + target + "\nMissing skills by demand: " + String.join(", ", missing));
        var fallback = missing.isEmpty()
                ? "You already cover the skills this target asks for. Focus on showing impact: quantify results in your profile and practise interview stories."
                : "You're " + readiness + "% ready for " + target + ". Start with " + missing.getFirst() + ", the most requested gap, and ship a small project with it"
                + (missing.size() > 1 ? "; then add " + missing.get(1) + "." : ".") + " Update your profile as you go: your match scores will rise with every skill.";
        return new Report(target, market.size(), readiness, demand, strengths, plan, Math.max(0, week - 1),
                coach.orElse(fallback), coach.isPresent() ? "ai" : "rules");
    }
}
