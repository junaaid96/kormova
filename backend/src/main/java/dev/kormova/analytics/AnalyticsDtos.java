package dev.kormova.analytics;

import dev.kormova.application.ApplicationDtos.CandidateApplication;
import dev.kormova.job.JobDtos.JobCard;
import dev.kormova.job.JobDtos.Responsiveness;
import dev.kormova.profile.ProfileDtos.Completeness;

import java.time.LocalDate;
import java.util.List;

public final class AnalyticsDtos {
    private AnalyticsDtos() {
    }

    public record Point(LocalDate date, long value) {
    }

    public record LabelValue(String key, String label, long value) {
    }

    public record JobPerformance(Long jobId, String title, String status, int views, long applicants, double conversion,
                                 Integer avgMatch, long hired) {
    }

    public record EmployerAnalytics(long openJobs, long totalApplicants, long newThisWeek, long upcomingInterviews,
                                    long hires, Integer avgMatchScore, Double avgDaysToHire, Responsiveness responsiveness,
                                    List<LabelValue> funnel, List<Point> applicationsPerDay, List<JobPerformance> jobs,
                                    List<LabelValue> topApplicantSkills, long pendingReview) {
    }

    public record CandidateDashboard(long applications, long active, long interviews, long offers, long saved, long alerts,
                                     Completeness completeness, List<LabelValue> byStage, List<JobCard> recommended,
                                     List<CandidateApplication> recentApplications) {
    }

    public record AdminDashboard(long candidates, long employers, long companies, long verifiedCompanies, long publishedJobs,
                                 long pendingJobs, long applications, long hires, long openReports,
                                 List<Point> signupsPerDay, List<Point> applicationsPerDay, List<LabelValue> jobsByCategory,
                                 List<LabelValue> jobsByStatus, List<LabelValue> pipeline, int liveConnections,
                                 String aiChatModel, String aiEmbeddingModel, boolean aiChat, boolean aiEmbeddings) {
    }
}
