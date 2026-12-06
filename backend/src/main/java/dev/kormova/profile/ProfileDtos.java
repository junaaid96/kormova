package dev.kormova.profile;

import dev.kormova.job.ExperienceLevel;
import dev.kormova.job.WorkMode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class ProfileDtos {
    private ProfileDtos() {
    }

    public record ExperienceDto(Long id, @NotBlank @Size(max = 140) String title, @NotBlank @Size(max = 140) String company,
                                LocalDate startDate, LocalDate endDate, boolean current, @Size(max = 4000) String description) {
    }

    public record EducationDto(Long id, @NotBlank @Size(max = 160) String school, @Size(max = 140) String degree,
                               @Size(max = 140) String field, @Min(1950) @Max(2100) Integer startYear,
                               @Min(1950) @Max(2100) Integer endYear) {
    }

    public record ResumeView(Long id, String fileName, String contentType, long sizeBytes, Instant uploadedAt,
                             boolean isDefault, int textLength) {
        public static ResumeView of(Resume r) {
            return new ResumeView(r.getId(), r.getFileName(), r.getContentType(), r.getSizeBytes(), r.getUploadedAt(),
                    r.isDefaultResume(), r.getExtractedText() == null ? 0 : r.getExtractedText().length());
        }
    }

    public record Completeness(int percent, List<String> tips) {
    }

    public record ProfileView(Long userId, String fullName, String email, String headline, String location, String phone,
                              String avatarColor, String summary, int yearsExperience, ExperienceLevel experienceLevel,
                              List<String> skills, String desiredTitle, Integer desiredSalary, WorkMode preferredWorkMode,
                              boolean openToWork, String linkedinUrl, String githubUrl, String portfolioUrl,
                              List<ExperienceDto> experiences, List<EducationDto> educations, List<ResumeView> resumes,
                              Completeness completeness) {
    }

    public record ProfileForm(
            @NotBlank @Size(max = 120) String fullName,
            @Size(max = 160) String headline,
            @Size(max = 120) String location,
            @Size(max = 40) String phone,
            @Size(max = 4000) String summary,
            @Min(0) @Max(60) int yearsExperience,
            @NotNull @Size(max = 40) List<@NotBlank @Size(max = 60) String> skills,
            @Size(max = 120) String desiredTitle,
            @PositiveOrZero Integer desiredSalary,
            WorkMode preferredWorkMode,
            boolean openToWork,
            @Size(max = 240) String linkedinUrl,
            @Size(max = 240) String githubUrl,
            @Size(max = 240) String portfolioUrl,
            @NotNull @Size(max = 20) List<@Valid ExperienceDto> experiences,
            @NotNull @Size(max = 10) List<@Valid EducationDto> educations) {
    }
}
