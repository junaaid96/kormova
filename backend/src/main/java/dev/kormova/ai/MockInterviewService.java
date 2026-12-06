package dev.kormova.ai;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** AI mock interview: tailored questions for a job, plus instant STAR-based feedback on practice answers. */
@Service
public class MockInterviewService {
    private final AiGateway ai;
    private final CandidateContext contexts;
    private final SkillCatalog catalog;

    public MockInterviewService(AiGateway ai, CandidateContext contexts, SkillCatalog catalog) {
        this.ai = ai;
        this.contexts = contexts;
        this.catalog = catalog;
    }

    public record Question(String question, String type, String focus, String tip) {
    }

    public record QuestionSet(String jobTitle, String company, List<Question> questions, String source) {
    }

    record AiQuestions(List<Question> questions) {
    }

    public record FeedbackRequest(@NotBlank @Size(max = 600) String question, @NotBlank @Size(max = 6000) String answer) {
    }

    public record Feedback(int score, boolean situation, boolean task, boolean action, boolean result, boolean metrics,
                           int words, List<String> strengths, List<String> improvements, String coachNote, String source) {
    }

    public QuestionSet questions(Long candidateId, @NotNull Long jobId) {
        var ctx = contexts.load(candidateId, jobId);
        var job = ctx.job();
        var generated = ai.entity("""
                        You are an interviewer preparing a realistic interview. Return 8 questions: 3 technical about the
                        job's key skills, 2 role-specific, 3 behavioural. type is one of technical, role, behavioral; focus is
                        the skill or competency; tip is one sentence on what a great answer covers.""",
                ctx.jobBrief() + "\nCandidate gaps: " + String.join(", ", ctx.match().missingSkills()), AiQuestions.class);
        return generated.filter(q -> q.questions() != null && q.questions().size() >= 4)
                .map(q -> new QuestionSet(job.getTitle(), job.getCompany().getName(), q.questions().stream()
                        .filter(x -> x != null && x.question() != null && !x.question().isBlank())
                        .map(MockInterviewService::normalize).limit(10).toList(), "ai"))
                .orElseGet(() -> new QuestionSet(job.getTitle(), job.getCompany().getName(), bank(ctx), "question-bank"));
    }

    /** Small models sometimes omit fields; keep the contract stable for the UI. */
    static Question normalize(Question q) {
        var type = q.type() == null || q.type().isBlank() ? "technical" : q.type().toLowerCase(java.util.Locale.ROOT);
        return new Question(q.question().trim(), type, q.focus() == null || q.focus().isBlank() ? "General" : q.focus(),
                q.tip() == null ? "Use a concrete example and finish with a measurable result." : q.tip());
    }

    private List<Question> bank(CandidateContext.Context ctx) {
        var job = ctx.job();
        var out = new ArrayList<Question>();
        var skills = catalog.canonicalAll(job.skillList());
        var templates = List.of(
                "How have you used %s in a real project? What problem did it solve and what would you do differently?",
                "What are the most common pitfalls with %s, and how do you avoid them?",
                "Explain %s to a new teammate, then tell me about its trade-offs.");
        for (int i = 0; i < Math.min(3, skills.size()); i++) {
            var s = skills.get(i);
            var missing = ctx.match().missingSkills().contains(s);
            out.add(new Question(templates.get(i).formatted(s), "technical", s,
                    missing ? "This is a gap in your profile: show how you'd ramp up and relate it to what you know." : "Use a concrete example with your role, the constraints and a measurable result."));
        }
        var family = RoleLibrary.FAMILIES.get(job.getCategory());
        family.questions().stream().limit(2).forEach(q -> out.add(new Question(q, "role", job.getCategory().label(), "Structure your answer, name trade-offs and finish with the outcome.")));
        out.add(new Question("What would your first 90 days as " + job.getTitle() + " at " + job.getCompany().getName() + " look like?", "role", "Planning",
                "Show you'd listen first, find quick wins, then commit to bigger goals."));
        RoleLibrary.BEHAVIORAL.stream().limit(3).forEach(q -> out.add(new Question(q, "behavioral", "Collaboration", "Use STAR: situation, task, action, result. Quantify the result.")));
        return out;
    }

    private static final Pattern SITUATION = Pattern.compile("\\b(when|while|at my (last|previous)|in my (last|previous|current)|we were|our team|the situation|context|last year|at \\w+, )", Pattern.CASE_INSENSITIVE);
    private static final Pattern TASK = Pattern.compile("\\b(my (goal|task|job|role|responsibility) was|i was (asked|responsible|tasked)|needed to|had to|the goal was|objective)", Pattern.CASE_INSENSITIVE);
    private static final Pattern ACTION = Pattern.compile("\\bi (built|led|designed|created|implemented|decided|wrote|organized|organised|proposed|analy[sz]ed|refactored|negotiated|introduced|set up|automated|migrated|coached|ran|launched|fixed|talked|worked)", Pattern.CASE_INSENSITIVE);
    private static final Pattern RESULT = Pattern.compile("\\b(as a result|result(ed)?|outcome|which (led|meant)|increased|reduced|improved|saved|cut|grew|launched|shipped|delivered|won)", Pattern.CASE_INSENSITIVE);
    private static final Pattern METRIC = Pattern.compile("(\\d+(\\.\\d+)?\\s?(%|percent|x|k|ms|seconds|hours|days|weeks|users|customers|\\$))|\\$\\d+", Pattern.CASE_INSENSITIVE);

    public Feedback feedback(FeedbackRequest req) {
        var a = req.answer();
        var words = a.trim().split("\\s+").length;
        boolean s = SITUATION.matcher(a).find(), t = TASK.matcher(a).find(), act = ACTION.matcher(a).find(),
                r = RESULT.matcher(a).find(), m = METRIC.matcher(a).find();
        var strengths = new ArrayList<String>();
        var improvements = new ArrayList<String>();
        if (s) strengths.add("You set the scene clearly.");
        else improvements.add("Open with the situation: where were you and what was at stake?");
        if (t) strengths.add("Your responsibility is clear.");
        else improvements.add("State your specific goal or responsibility.");
        if (act) strengths.add("You describe what you personally did.");
        else improvements.add("Use 'I' statements to show your own actions, not just the team's.");
        if (r) strengths.add("You close with an outcome.");
        else improvements.add("End with the result: what changed because of you?");
        if (m) strengths.add("Numbers make your impact concrete.");
        else improvements.add("Quantify the impact (time saved, % improvement, users, revenue).");
        if (words < 60) improvements.add("Expand a little: aim for 1-2 minutes (about 150-250 words).");
        if (words > 350) improvements.add("Tighten it: keep the answer under about 2 minutes.");
        var score = (s ? 15 : 0) + (t ? 15 : 0) + (act ? 25 : 0) + (r ? 20 : 0) + (m ? 15 : 0) + (words >= 60 && words <= 350 ? 10 : 0);
        var coach = ai.text("You are a supportive interview coach. In 3 short sentences, give specific feedback on this answer and one improved opening line.",
                "Question: " + req.question() + "\nAnswer: " + a);
        return new Feedback(score, s, t, act, r, m, words, strengths, improvements, coach.orElse(defaultNote(score)), coach.isPresent() ? "ai" : "rules");
    }

    private static String defaultNote(int score) {
        if (score >= 80) return "Strong, well-structured answer. Practise saying it out loud so it sounds natural, not memorised.";
        if (score >= 50) return "Good foundation. Add the missing STAR parts above and one concrete number to make it memorable.";
        return "Restructure the answer with STAR: one sentence of context, your goal, two or three actions you took, and the measurable result.";
    }

    static String lower(String s) {
        return s.toLowerCase(Locale.ROOT);
    }
}
