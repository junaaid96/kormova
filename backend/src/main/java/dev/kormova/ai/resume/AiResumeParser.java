package dev.kormova.ai.resume;

import dev.kormova.ai.AiGateway;
import dev.kormova.ai.SkillCatalog;
import org.springframework.stereotype.Component;

import java.util.*;

/** LLM-powered parser (Spring AI structured output) that refines the heuristic result. */
@Component
public class AiResumeParser {
    private final AiGateway ai;
    private final SkillCatalog catalog;

    public AiResumeParser(AiGateway ai, SkillCatalog catalog) {
        this.ai = ai;
        this.catalog = catalog;
    }

    record AiResume(String fullName, String headline, String location, String summary, Integer yearsExperience,
                    List<String> skills, List<ParsedResume.Job> experiences, List<ParsedResume.School> educations) {
    }

    public Optional<ParsedResume> refine(String text, ParsedResume base) {
        var trimmed = text.length() > 9000 ? text.substring(0, 9000) : text;
        return ai.entity("""
                        You extract structured data from resumes. Use only facts present in the text; never invent.
                        Dates as written (e.g. "Jan 2021"); end is null and current is true for ongoing roles.
                        headline: the person's professional title in under 10 words. summary: 2-3 sentences in first person.
                        skills: concrete technical and professional skills (max 25).""",
                "Resume:\n" + trimmed, AiResume.class)
                .map(r -> merge(base, r));
    }

    private ParsedResume merge(ParsedResume base, AiResume r) {
        var skills = new LinkedHashSet<>(catalog.canonicalAll(r.skills() == null ? List.of() : r.skills()));
        skills.addAll(base.skills());
        var experiences = r.experiences() == null || r.experiences().isEmpty() ? base.experiences()
                : r.experiences().stream().filter(e -> e != null && e.title() != null && !e.title().isBlank()).limit(10).toList();
        var educations = r.educations() == null || r.educations().isEmpty() ? base.educations()
                : r.educations().stream().filter(e -> e != null && e.school() != null && !e.school().isBlank()).limit(5).toList();
        return new ParsedResume(pick(r.fullName(), base.fullName()), base.email(), base.phone(), pick(r.location(), base.location()),
                pick(r.headline(), base.headline()), pick(r.summary(), base.summary()),
                r.yearsExperience() != null && r.yearsExperience() >= 0 && r.yearsExperience() <= 50 ? r.yearsExperience() : base.yearsExperience(),
                List.copyOf(skills).subList(0, Math.min(30, skills.size())), experiences, educations, base.links(), "ai", List.of());
    }

    private static String pick(String preferred, String fallback) {
        return preferred != null && !preferred.isBlank() && !preferred.equalsIgnoreCase("null") ? preferred.trim() : fallback;
    }
}
