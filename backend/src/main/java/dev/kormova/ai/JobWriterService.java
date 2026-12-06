package dev.kormova.ai;

import dev.kormova.job.EmploymentType;
import dev.kormova.job.ExperienceLevel;
import dev.kormova.job.JobCategory;
import dev.kormova.job.WorkMode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.stream.Collectors;

/**
 * AI job-description writer. With a language model it drafts a tailored posting (Spring AI structured output);
 * without one it assembles a solid draft from the {@link RoleLibrary}. Either way the result is run through the
 * {@link BiasChecker} so employers see an inclusivity score before publishing.
 */
@Service
public class JobWriterService {
    private final AiGateway ai;
    private final SkillCatalog catalog;
    private final BiasChecker bias;

    public JobWriterService(AiGateway ai, SkillCatalog catalog, BiasChecker bias) {
        this.ai = ai;
        this.catalog = catalog;
        this.bias = bias;
    }

    public record WriteRequest(@NotBlank @Size(max = 160) String title, @NotNull JobCategory category,
                               @NotNull ExperienceLevel level, EmploymentType employmentType, WorkMode workMode,
                               @Size(max = 120) String location, @Size(max = 20) List<String> skills,
                               @Size(max = 160) String companyName, @Size(max = 1000) String notes) {
    }

    public record Draft(String summary, String description, String responsibilities, String requirements, String benefits,
                        List<String> skills, String source, BiasChecker.Report inclusivity) {
    }

    /** Shape the model fills in. */
    record AiDraft(String summary, String description, List<String> responsibilities, List<String> requirements,
                   List<String> niceToHave, List<String> benefits, List<String> skills) {
    }

    public Draft write(WriteRequest req) {
        var family = RoleLibrary.FAMILIES.get(req.category());
        var skills = new LinkedHashSet<>(catalog.canonicalAll(req.skills() == null ? List.of() : req.skills()));
        if (skills.size() < 3) family.skills().stream().limit(6 - skills.size()).forEach(skills::add);
        var company = req.companyName() == null || req.companyName().isBlank() ? "our company" : req.companyName();

        var aiDraft = ai.entity("""
                        You are an expert technical recruiter who writes inclusive, specific, concise job postings.
                        Rules: speak to the candidate as "you"; no gendered words, hype words (rockstar, ninja) or age hints;
                        keep must-have requirements to at most 6; responsibilities 5-7 bullets; summary one sentence.
                        Respond only with the requested JSON fields.""",
                "Write a job posting.\nTitle: " + req.title() + "\nCompany: " + company + "\nFamily: " + req.category().label()
                        + "\nLevel: " + req.level().label() + "\nWork mode: " + (req.workMode() == null ? "unspecified" : req.workMode().label())
                        + "\nLocation: " + (req.location() == null ? "unspecified" : req.location())
                        + "\nKey skills: " + String.join(", ", skills)
                        + (req.notes() == null || req.notes().isBlank() ? "" : "\nHiring manager notes: " + req.notes()),
                AiDraft.class);

        Draft draft = aiDraft.filter(d -> d.description() != null && d.responsibilities() != null && !d.responsibilities().isEmpty())
                .map(d -> {
                    var req2 = new ArrayList<>(nonNull(d.requirements()));
                    if (!nonNull(d.niceToHave()).isEmpty()) req2.add("Nice to have: " + String.join(", ", d.niceToHave()));
                    var merged = new LinkedHashSet<>(skills);
                    merged.addAll(catalog.canonicalAll(nonNull(d.skills())));
                    return new Draft(d.summary(), d.description(), bullets(d.responsibilities()), bullets(req2),
                            bullets(nonNull(d.benefits()).isEmpty() ? benefits(req.workMode()) : d.benefits()),
                            List.copyOf(merged).subList(0, Math.min(10, merged.size())), "ai", null);
                })
                .orElseGet(() -> template(req, family, List.copyOf(skills), company));
        var full = String.join("\n", draft.summary(), draft.description(), draft.responsibilities(), draft.requirements(), draft.benefits());
        return new Draft(draft.summary(), draft.description(), draft.responsibilities(), draft.requirements(), draft.benefits(),
                draft.skills(), draft.source(), bias.check(full, true));
    }

    /** Deterministic draft without calling a model (used by seed data and as the fallback). */
    public Draft templateOnly(WriteRequest req) {
        var family = RoleLibrary.FAMILIES.get(req.category());
        var skills = new LinkedHashSet<>(catalog.canonicalAll(req.skills() == null ? List.of() : req.skills()));
        if (skills.size() < 3) family.skills().stream().limit(6 - skills.size()).forEach(skills::add);
        return template(req, family, List.copyOf(skills), req.companyName() == null ? "our company" : req.companyName());
    }

    private Draft template(WriteRequest req, RoleLibrary.Family family, List<String> skills, String company) {
        var title = req.title().trim();
        var summary = company + " is hiring " + article(title) + " " + title + " to " + family.mission() + ".";
        var mode = req.workMode() == null ? "" : switch (req.workMode()) {
            case REMOTE -> " This is a fully remote role" + (req.location() == null ? "." : ", open to candidates in " + req.location() + ".");
            case HYBRID -> " This is a hybrid role based in " + (req.location() == null ? "our office" : req.location()) + ".";
            case ONSITE -> " This role is based in our " + (req.location() == null ? "" : req.location() + " ") + "office.";
        };
        var description = "As " + article(title) + " " + title + " at " + company + ", you'll " + family.mission() + ". "
                + RoleLibrary.scope(req.level()) + mode + "\n\nYou'll work with " + String.join(", ", skills.subList(0, Math.min(5, skills.size())))
                + " and a team that values ownership, kindness and continuous learning."
                + (req.notes() == null || req.notes().isBlank() ? "" : "\n\n" + req.notes().trim());
        var resp = new ArrayList<>(family.responsibilities().subList(0, Math.min(5, family.responsibilities().size())));
        if (!skills.isEmpty()) resp.add("Use " + String.join(" and ", skills.subList(0, Math.min(2, skills.size()))) + " to deliver high-quality work");
        var years = req.level().minYears();
        var requirements = new ArrayList<String>();
        requirements.add(years == 0 ? "A strong foundation and eagerness to learn; internships, projects or bootcamps count" : years + "+ years of relevant experience, or equivalent demonstrated skill");
        skills.stream().limit(4).forEach(s -> requirements.add("Hands-on experience with " + s));
        requirements.add("Clear written and spoken communication in English");
        if (skills.size() > 4) requirements.add("Nice to have: " + String.join(", ", skills.subList(4, skills.size())));
        return new Draft(summary, description, bullets(resp), bullets(requirements), bullets(benefits(req.workMode())), skills, "template", null);
    }

    private static List<String> benefits(WorkMode mode) {
        var list = new ArrayList<>(List.of("Competitive salary and equity", "Health insurance for you and your family",
                "Annual learning budget", "Generous paid time off and parental leave"));
        list.add(mode == WorkMode.REMOTE ? "Home-office stipend and flexible hours" : mode == WorkMode.HYBRID ? "Flexible hybrid schedule" : "Modern office with meals and commuter support");
        return list;
    }

    private static String bullets(List<String> items) {
        return items.stream().filter(s -> s != null && !s.isBlank()).map(s -> "- " + s.trim().replaceFirst("^[-*•]\\s*", "")).collect(Collectors.joining("\n"));
    }

    private static <T> List<T> nonNull(List<T> list) {
        return list == null ? List.of() : list;
    }

    private static String article(String word) {
        return word.isEmpty() || "aeiouAEIOU".indexOf(word.charAt(0)) < 0 ? "a" : "an";
    }
}
