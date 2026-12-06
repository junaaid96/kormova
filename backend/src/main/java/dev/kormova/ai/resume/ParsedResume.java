package dev.kormova.ai.resume;

import java.util.List;

/** Structured profile extracted from a resume. {@code source} is "ai" or "heuristic". */
public record ParsedResume(String fullName, String email, String phone, String location, String headline, String summary,
                           Integer yearsExperience, List<String> skills, List<Job> experiences, List<School> educations,
                           List<String> links, String source, List<String> notes) {

    public record Job(String title, String company, String start, String end, boolean current, String description) {
    }

    public record School(String school, String degree, String field, Integer startYear, Integer endYear) {
    }
}
