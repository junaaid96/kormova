package dev.kormova.job;

import dev.kormova.company.Company;
import dev.kormova.job.JobDtos.*;

public final class JobMapper {
    private JobMapper() {
    }

    public static CompanyRef ref(Company c) {
        return new CompanyRef(c.getId(), c.getSlug(), c.getName(), c.getBrandColor(), c.isVerified(), c.getIndustry());
    }

    public static JobCard card(Job j, Integer matchScore, boolean saved, boolean applied) {
        var skills = j.skillList();
        return new JobCard(j.getId(), j.getSlug(), j.getTitle(), j.getSummary(), ref(j.getCompany()), j.getCategory(),
                j.getCategory().label(), j.getEmploymentType(), j.getWorkMode(), j.getExperienceLevel(), j.getLocation(),
                j.getSalaryMin(), j.getSalaryMax(), j.getSalaryCurrency(), skills.subList(0, Math.min(6, skills.size())),
                j.isFeatured(), j.getPublishedAt(), matchScore, saved, applied);
    }

    public static EmployerJobView employerView(Job j) {
        return new EmployerJobView(j.getId(), j.getSlug(), j.getTitle(), j.getSummary(), j.getDescription(),
                j.getResponsibilities(), j.getRequirements(), j.getBenefits(), j.skillList(), j.getCategory(),
                j.getEmploymentType(), j.getWorkMode(), j.getExperienceLevel(), j.getLocation(), j.getSalaryMin(),
                j.getSalaryMax(), j.getOpenings(), j.getExpiresAt(), j.getStatus(), j.getModerationNote());
    }
}
