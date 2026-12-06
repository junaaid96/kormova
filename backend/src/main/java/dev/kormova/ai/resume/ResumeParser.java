package dev.kormova.ai.resume;

import java.util.Optional;

/** One strategy for turning resume text into a structured profile (heuristic, AI, ...). */
public interface ResumeParser {
    Optional<ParsedResume> parse(String text);
}
