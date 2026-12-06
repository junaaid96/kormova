package dev.kormova.job;

import dev.kormova.common.PageResponse;
import jakarta.validation.constraints.*;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class JobDtos {
    private JobDtos() {
    }

    public record CompanyRef(Long id, String slug, String name, String brandColor, boolean verified, String industry) {
    }

    public record JobCard(Long id, String slug, String title, String summary, CompanyRef company, JobCategory category,
                          String categoryLabel, EmploymentType employmentType, WorkMode workMode, ExperienceLevel level,
                          String location, Integer salaryMin, Integer salaryMax, String currency, List<String> skills,
                          boolean featured, Instant publishedAt, Integer matchScore, boolean saved, boolean applied) {
    }

    /** How quickly the employer answers applicants ("ghosting guard"). */
    public record Responsiveness(Double avgResponseDays, Integer responseRate, long sampleSize, String label) {
    }

    /** Where the posted salary sits compared with similar published roles. */
    public record SalaryComparison(Integer marketMedian, Integer jobMidpoint, Integer percentDiff, long sampleSize, String label) {
    }

    public record JobDetail(Long id, String slug, String title, String summary, String description, String responsibilities,
                            String requirements, String benefits, List<String> skills, CompanyRef company, String companyTagline,
                            String companySize, String companyHeadquarters, JobCategory category, String categoryLabel,
                            EmploymentType employmentType, WorkMode workMode, ExperienceLevel level, String location,
                            Integer salaryMin, Integer salaryMax, String currency, int openings, JobStatus status,
                            boolean featured, Instant publishedAt, LocalDate expiresAt, int viewCount, long applicants,
                            Responsiveness responsiveness, SalaryComparison salary, boolean saved, boolean applied) {
    }

    public record FacetValue(String value, String label, long count) {
    }

    public record Facets(List<FacetValue> category, List<FacetValue> employmentType, List<FacetValue> workMode,
                         List<FacetValue> level) {
    }

    public record SearchResult(PageResponse<JobCard> page, Facets facets, boolean semantic, boolean personalized) {
    }

    public record JobForm(
            @NotBlank @Size(max = 160) String title,
            @Size(max = 400) String summary,
            @NotBlank @Size(max = 20000) String description,
            @Size(max = 8000) String responsibilities,
            @Size(max = 8000) String requirements,
            @Size(max = 4000) String benefits,
            @NotNull @Size(max = 25) List<@NotBlank @Size(max = 60) String> skills,
            @NotNull JobCategory category,
            @NotNull EmploymentType employmentType,
            @NotNull WorkMode workMode,
            @NotNull ExperienceLevel level,
            @NotBlank @Size(max = 120) String location,
            @PositiveOrZero Integer salaryMin,
            @PositiveOrZero Integer salaryMax,
            @Min(1) @Max(100) Integer openings,
            @Future LocalDate expiresAt,
            boolean publish) {
        @AssertTrue(message = "salaryMin must not exceed salaryMax")
        public boolean isSalaryRangeValid() {
            return salaryMin == null || salaryMax == null || salaryMin <= salaryMax;
        }
    }

    public record EmployerJobRow(Long id, String slug, String title, JobStatus status, String location, WorkMode workMode,
                                 Instant createdAt, Instant publishedAt, LocalDate expiresAt, long applicants,
                                 long newApplicants, int views, String moderationNote) {
    }

    public record EmployerJobView(Long id, String slug, String title, String summary, String description,
                                  String responsibilities, String requirements, String benefits, List<String> skills,
                                  JobCategory category, EmploymentType employmentType, WorkMode workMode,
                                  ExperienceLevel level, String location, Integer salaryMin, Integer salaryMax,
                                  int openings, LocalDate expiresAt, JobStatus status, String moderationNote) {
    }

    public record ReportRequest(@NotBlank @Size(max = 40) String reason, @Size(max = 500) String details) {
    }
}
