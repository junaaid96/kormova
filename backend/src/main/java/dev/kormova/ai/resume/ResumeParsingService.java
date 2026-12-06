package dev.kormova.ai.resume;

import dev.kormova.common.ApiException;
import org.springframework.stereotype.Service;

/** Chain: heuristic parse first (always works), then AI refinement when a model is reachable. */
@Service
public class ResumeParsingService {
    private final HeuristicResumeParser heuristic;
    private final AiResumeParser ai;

    public ResumeParsingService(HeuristicResumeParser heuristic, AiResumeParser ai) {
        this.heuristic = heuristic;
        this.ai = ai;
    }

    public ParsedResume parse(String text) {
        var base = heuristic.parse(text).orElseThrow(() -> ApiException.badRequest("This resume has no readable text"));
        return ai.refine(text, base).orElse(base);
    }
}
