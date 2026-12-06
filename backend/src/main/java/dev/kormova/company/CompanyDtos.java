package dev.kormova.company;

import dev.kormova.job.JobDtos.JobCard;
import dev.kormova.job.JobDtos.Responsiveness;
import jakarta.validation.constraints.*;

import java.util.List;

public final class CompanyDtos {
    private CompanyDtos() {
    }

    public record CompanySummary(Long id, String slug, String name, String tagline, String industry, String sizeRange,
                                 String headquarters, String brandColor, boolean verified, long openJobs, String responsiveness) {
    }

    public record CompanyDetail(Long id, String slug, String name, String tagline, String description, String industry,
                                String sizeRange, String website, String headquarters, Integer foundedYear,
                                String brandColor, List<String> perks, boolean verified, List<JobCard> openJobs,
                                Responsiveness responsiveness, long hires) {
    }

    public record CompanyForm(
            @NotBlank @Size(max = 160) String name,
            @Size(max = 240) String tagline,
            @Size(max = 6000) String description,
            @NotBlank @Size(max = 80) String industry,
            @Size(max = 40) String sizeRange,
            @Size(max = 240) @Pattern(regexp = "^$|^https?://.+", message = "must start with http:// or https://") String website,
            @Size(max = 120) String headquarters,
            @Min(1800) @Max(2100) Integer foundedYear,
            @Pattern(regexp = "^#[0-9a-fA-F]{6}$", message = "must be a hex colour like #4f46e5") String brandColor,
            @Size(max = 12) List<@Size(max = 60) String> perks) {
    }
}
