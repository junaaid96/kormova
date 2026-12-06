package dev.kormova.ai;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.stereotype.Service;

import java.util.List;

/** Drafts a tailored cover letter from the candidate's profile and the match analysis. */
@Service
public class CoverLetterService {
    private final AiGateway ai;
    private final CandidateContext contexts;

    public CoverLetterService(AiGateway ai, CandidateContext contexts) {
        this.ai = ai;
        this.contexts = contexts;
    }

    public record Request(@NotNull Long jobId, @Pattern(regexp = "professional|enthusiastic|concise") String tone,
                          @Size(max = 600) String highlights) {
    }

    public record Letter(String text, String tone, List<String> usedSkills, String source) {
    }

    public Letter write(Long candidateId, Request req) {
        var ctx = contexts.load(candidateId, req.jobId());
        var tone = req.tone() == null ? "professional" : req.tone();
        var matched = ctx.match().matchedSkills();
        return ai.text("""
                                You write honest, specific cover letters (180-260 words, or 120 for concise tone) in first person.
                                Use only facts from the profile; never invent employers, numbers or degrees. No placeholders.
                                Plain text with paragraphs, starting with "Dear <Company> hiring team," and ending with the candidate's name.""",
                        ctx.profileBrief() + "\n\n" + ctx.jobBrief() + "\nMatched skills: " + String.join(", ", matched)
                                + "\nTone: " + tone + (req.highlights() == null ? "" : "\nThings to highlight: " + req.highlights()))
                .map(text -> new Letter(text, tone, matched, "ai"))
                .orElseGet(() -> new Letter(template(ctx, tone, req.highlights()), tone, matched, "template"));
    }

    static String template(CandidateContext.Context ctx, String tone, String highlights) {
        var job = ctx.job();
        var company = job.getCompany().getName();
        var p = ctx.profile();
        var matched = ctx.match().matchedSkills();
        var skills = matched.isEmpty() ? String.join(", ", p.skillList().stream().limit(3).toList()) : String.join(", ", matched.stream().limit(4).toList());
        var role = p.getUser().getHeadline() != null ? p.getUser().getHeadline() : p.getDesiredTitle() != null ? p.getDesiredTitle() : "professional";
        var opener = switch (tone) {
            case "enthusiastic" -> "I was genuinely excited to see the " + job.getTitle() + " opening at " + company + ", and I'd love to bring my experience to your team.";
            case "concise" -> "I'm applying for the " + job.getTitle() + " role at " + company + ".";
            default -> "I am writing to apply for the " + job.getTitle() + " position at " + company + ".";
        };
        var sb = new StringBuilder("Dear ").append(company).append(" hiring team,\n\n").append(opener).append(' ')
                .append("As a ").append(role).append(" with ").append(p.getYearsExperience()).append(" years of experience, I work every day with ")
                .append(skills).append(".\n\n");
        if (!ctx.experiences().isEmpty() && !"concise".equals(tone)) {
            var e = ctx.experiences().getFirst();
            sb.append("Most recently, as ").append(e.getTitle()).append(" at ").append(e.getCompany()).append(", ")
                    .append(e.getDescription() != null && !e.getDescription().isBlank() ? lowerFirst(e.getDescription().trim()) : "I took ownership of work much like what this role describes")
                    .append(e.getDescription() != null && e.getDescription().trim().endsWith(".") ? "" : ".").append("\n\n");
        }
        if (highlights != null && !highlights.isBlank()) sb.append(highlights.trim()).append("\n\n");
        if (!ctx.match().missingSkills().isEmpty() && !"concise".equals(tone)) {
            sb.append("I'm also actively deepening my skills in ").append(ctx.match().missingSkills().getFirst())
                    .append(", and I enjoy picking up new tools quickly.\n\n");
        }
        var why = job.getCompany().getTagline() != null ? "I admire " + company + "'s mission: " + lowerFirst(job.getCompany().getTagline().replaceAll("\\.$", "")) + "."
                : "I'm drawn to " + company + "'s work in " + job.getCompany().getIndustry().toLowerCase() + ".";
        sb.append(why).append(" I would welcome the chance to discuss how I can help your team.\n\nBest regards,\n").append(ctx.name());
        return sb.toString();
    }

    private static String lowerFirst(String s) {
        return s.isEmpty() ? s : Character.toLowerCase(s.charAt(0)) + s.substring(1);
    }
}
