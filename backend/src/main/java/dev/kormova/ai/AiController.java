package dev.kormova.ai;

import dev.kormova.ai.match.MatchModels.MatchResult;
import dev.kormova.ai.match.MatchService;
import dev.kormova.ai.resume.ParsedResume;
import dev.kormova.ai.resume.ResumeParsingService;
import dev.kormova.common.ApiException;
import dev.kormova.job.JobRepository;
import dev.kormova.profile.ProfileService;
import dev.kormova.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

/**
 * Spring AI features. Every endpoint degrades gracefully: the response says {@code source} = "ai" when a model
 * produced it, or a deterministic engine name ("heuristic", "template", "rules", "question-bank") otherwise.
 */
@RestController
@RequestMapping("/api/ai")
@Tag(name = "AI career & hiring tools")
public class AiController {
    private final AiGateway ai;
    private final JobIndexService index;
    private final ResumeParsingService resumeParser;
    private final ProfileService profiles;
    private final MatchService match;
    private final JobRepository jobs;
    private final JobWriterService writer;
    private final BiasChecker bias;
    private final CoverLetterService coverLetters;
    private final MockInterviewService interviews;
    private final SkillGapService skillGap;
    private final CandidateContext contexts;

    public AiController(AiGateway ai, JobIndexService index, ResumeParsingService resumeParser, ProfileService profiles,
                        MatchService match, JobRepository jobs, JobWriterService writer, BiasChecker bias,
                        CoverLetterService coverLetters, MockInterviewService interviews, SkillGapService skillGap,
                        CandidateContext contexts) {
        this.ai = ai;
        this.index = index;
        this.resumeParser = resumeParser;
        this.profiles = profiles;
        this.match = match;
        this.jobs = jobs;
        this.writer = writer;
        this.bias = bias;
        this.coverLetters = coverLetters;
        this.interviews = interviews;
        this.skillGap = skillGap;
        this.contexts = contexts;
    }

    public record Status(boolean chat, boolean embeddings, String chatProvider, String chatModel, String embeddingModel, long indexedJobs) {
    }

    public record ParseRequest(@NotNull Long resumeId) {
    }

    public record BiasRequest(@NotNull @Size(max = 30000) String text, Boolean salaryPublished) {
    }

    public record MatchExplanation(MatchResult match, String summary, String source) {
    }

    @GetMapping("/status")
    Status status() {
        return new Status(ai.chatAvailable(), ai.embeddingAvailable(), ai.chatProvider(), ai.chatModelName(), ai.embeddingModelName(), index.indexedCount());
    }

    @PostMapping("/resume/parse")
    @PreAuthorize("hasRole('CANDIDATE')")
    @Operation(summary = "Parse an uploaded resume into a structured profile (AI with heuristic fallback)")
    ParsedResume parse(@Valid @RequestBody ParseRequest req, Authentication auth) {
        var resume = profiles.ownResume(CurrentUser.require(auth), req.resumeId());
        if (resume.getExtractedText() == null || resume.getExtractedText().isBlank()) throw ApiException.badRequest("No text could be read from this resume");
        return resumeParser.parse(resume.getExtractedText());
    }

    @GetMapping("/match/{jobId}")
    @PreAuthorize("hasRole('CANDIDATE')")
    @Transactional(readOnly = true)
    @Operation(summary = "Explainable match score for a job; ?explain=true adds an AI-written summary")
    MatchExplanation match(@PathVariable Long jobId, @RequestParam(defaultValue = "false") boolean explain, Authentication auth) {
        var ctx = contexts.load(CurrentUser.require(auth), jobId);
        var result = ctx.match();
        String summary = null;
        if (explain) {
            summary = ai.text("Explain in 2 friendly sentences why this candidate is or is not a good fit, and the single best next step.",
                    ctx.profileBrief() + "\n\n" + ctx.jobBrief() + "\nScore: " + result.score() + "\nReasons: "
                            + result.reasons().stream().map(r -> (r.positive() ? "+ " : "- ") + r.text()).toList()).orElse(null);
        }
        if (summary == null) {
            summary = result.label() + " (" + result.score() + "%). " + result.reasons().stream().filter(r -> r.positive()).findFirst().map(r -> r.text() + ".").orElse("")
                    + (result.missingSkills().isEmpty() ? " You cover every listed skill." : " Biggest gap: " + result.missingSkills().getFirst() + ".");
            return new MatchExplanation(result, summary, "rules");
        }
        return new MatchExplanation(result, summary, "ai");
    }

    @PostMapping("/job-writer")
    @PreAuthorize("hasRole('EMPLOYER')")
    @Operation(summary = "Draft a job description (AI or role-library template) with an inclusivity report")
    JobWriterService.Draft write(@Valid @RequestBody JobWriterService.WriteRequest req) {
        return writer.write(req);
    }

    @PostMapping("/bias-check")
    @PreAuthorize("hasAnyRole('EMPLOYER','ADMIN')")
    @Operation(summary = "Inclusive-language and quality check for a job description")
    BiasChecker.Report biasCheck(@Valid @RequestBody BiasRequest req) {
        return bias.check(req.text(), Boolean.TRUE.equals(req.salaryPublished()));
    }

    @PostMapping("/cover-letter")
    @PreAuthorize("hasRole('CANDIDATE')")
    CoverLetterService.Letter coverLetter(@Valid @RequestBody CoverLetterService.Request req, Authentication auth) {
        return coverLetters.write(CurrentUser.require(auth), req);
    }

    public record InterviewRequest(@NotNull Long jobId) {
    }

    @PostMapping("/mock-interview")
    @PreAuthorize("hasRole('CANDIDATE')")
    MockInterviewService.QuestionSet mockInterview(@Valid @RequestBody InterviewRequest req, Authentication auth) {
        return interviews.questions(CurrentUser.require(auth), req.jobId());
    }

    @PostMapping("/interview-feedback")
    @PreAuthorize("hasRole('CANDIDATE')")
    MockInterviewService.Feedback feedback(@Valid @RequestBody MockInterviewService.FeedbackRequest req) {
        return interviews.feedback(req);
    }

    @PostMapping("/skill-gap")
    @PreAuthorize("hasRole('CANDIDATE')")
    SkillGapService.Report skillGap(@Valid @RequestBody SkillGapService.Request req, Authentication auth) {
        return skillGap.analyze(CurrentUser.require(auth), req);
    }

    @PostMapping("/reindex")
    @PreAuthorize("hasRole('ADMIN')")
    java.util.Map<String, Integer> reindex() {
        return java.util.Map.of("indexed", index.reindexAll());
    }
}
