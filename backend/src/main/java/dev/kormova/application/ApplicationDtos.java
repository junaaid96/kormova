package dev.kormova.application;

import dev.kormova.ai.match.MatchModels.MatchResult;
import dev.kormova.job.JobDtos.JobCard;
import dev.kormova.profile.ProfileDtos.ProfileView;
import dev.kormova.profile.ProfileDtos.ResumeView;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.Set;

public final class ApplicationDtos {
    private ApplicationDtos() {
    }

    public record ApplyRequest(Long resumeId, @Size(max = 6000) String coverLetter) {
    }

    public record StageMove(@NotNull ApplicationStage stage, @Size(max = 400) String note) {
    }

    public record ReviewRequest(@Min(1) @Max(5) Integer rating, @Size(max = 4000) String notes) {
    }

    public record TimelineItem(ApplicationStage fromStage, ApplicationStage toStage, String label, String note,
                               Instant createdAt, boolean byEmployer) {
    }

    public record InterviewBrief(Long id, String title, Instant scheduledAt, int durationMinutes, String mode,
                                 String location, String status) {
    }

    public record CandidateApplication(Long id, JobCard job, ApplicationStage stage, String stageLabel, Integer matchScore,
                                       Instant createdAt, Instant stageChangedAt, List<TimelineItem> timeline,
                                       InterviewBrief nextInterview, long unreadMessages, boolean canWithdraw,
                                       String coverLetter) {
    }

    public record PipelineCard(Long id, Long candidateId, String candidateName, String avatarColor, String headline,
                               String location, Integer matchScore, Integer rating, ApplicationStage stage,
                               Instant appliedAt, Instant stageChangedAt, List<String> topSkills, boolean hasResume,
                               long unreadMessages, Instant nextInterviewAt, int daysInStage) {
    }

    public record PipelineColumn(ApplicationStage stage, String label, List<PipelineCard> cards) {
    }

    public record Pipeline(Long jobId, String jobTitle, String jobSlug, String jobStatus, long total,
                           List<PipelineColumn> columns) {
    }

    public record ApplicantDetail(Long id, Long jobId, String jobTitle, ApplicationStage stage, Integer matchScore,
                                  MatchResult match, Integer rating, String notes, String coverLetter, Instant appliedAt,
                                  ProfileView candidate, ResumeView resume, List<TimelineItem> timeline,
                                  List<InterviewBrief> interviews, Set<ApplicationStage> allowedMoves) {
    }

    public record TalentCard(Long candidateId, String name, String avatarColor, String headline, String location,
                             int yearsExperience, List<String> skills, int matchScore, String matchLabel,
                             List<String> matchedSkills, boolean alreadyApplied) {
    }
}
