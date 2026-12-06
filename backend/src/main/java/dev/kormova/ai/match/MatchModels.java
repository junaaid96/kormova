package dev.kormova.ai.match;

import dev.kormova.job.EmploymentType;
import dev.kormova.job.ExperienceLevel;
import dev.kormova.job.WorkMode;

import java.util.List;
import java.util.Set;

/** Immutable inputs and outputs of the explainable match engine. */
public final class MatchModels {
    private MatchModels() {
    }

    public record CandidateSnapshot(Long userId, Set<String> skills, int yearsExperience, WorkMode preferredWorkMode,
                                    Integer desiredSalary, String desiredTitle, String headline) {
    }

    public record JobSnapshot(Long jobId, String title, List<String> skills, ExperienceLevel level, WorkMode workMode,
                              EmploymentType employmentType, Integer salaryMin, Integer salaryMax) {
    }

    /** {@code semanticSimilarity} is the cosine similarity of profile and job embeddings, or null without an embedding model. */
    public record MatchContext(CandidateSnapshot candidate, JobSnapshot job, Double semanticSimilarity) {
    }

    public record Reason(boolean positive, String text) {
    }

    /** Score of one factor in [0,1] with the reasons that explain it. */
    public record FactorResult(String key, String label, int weight, double score, List<Reason> reasons) {
    }

    public record FactorView(String key, String label, int weight, int score) {
    }

    public record MatchResult(int score, String label, List<String> matchedSkills, List<String> missingSkills,
                              List<FactorView> factors, List<Reason> reasons, boolean semantic) {
    }
}
