package dev.kormova.job;

import dev.kormova.ai.SkillCatalog;
import dev.kormova.application.ApplicationRepository;
import dev.kormova.application.ApplicationStage;
import dev.kormova.common.ApiException;
import dev.kormova.common.Csv;
import dev.kormova.common.Slugs;
import dev.kormova.insights.ResponsivenessService;
import dev.kormova.insights.SalaryInsightsService;
import dev.kormova.job.JobDtos.*;
import dev.kormova.user.User;
import dev.kormova.user.UserRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** Posting lifecycle: draft → (review) → published → closed, with ownership checks for employers. */
@Service
public class JobService {
    public static final int DEFAULT_LIFETIME_DAYS = 60;

    private final JobRepository jobs;
    private final UserRepository users;
    private final ApplicationRepository applications;
    private final SavedJobRepository saved;
    private final JobReportRepository reports;
    private final SkillCatalog catalog;
    private final ResponsivenessService responsiveness;
    private final SalaryInsightsService salaries;
    private final ApplicationEventPublisher events;

    public JobService(JobRepository jobs, UserRepository users, ApplicationRepository applications, SavedJobRepository saved,
                      JobReportRepository reports, SkillCatalog catalog, ResponsivenessService responsiveness,
                      SalaryInsightsService salaries, ApplicationEventPublisher events) {
        this.jobs = jobs;
        this.users = users;
        this.applications = applications;
        this.saved = saved;
        this.reports = reports;
        this.catalog = catalog;
        this.responsiveness = responsiveness;
        this.salaries = salaries;
        this.events = events;
    }

    // ---------- public

    @Transactional
    public JobDetail detail(String slug, Long viewerId) {
        var job = jobs.findBySlug(slug).orElseThrow(() -> ApiException.notFound("Job"));
        var ownerView = viewerId != null && users.findById(viewerId)
                .map(u -> u.getCompany() != null && u.getCompany().getId().equals(job.getCompany().getId()) || u.getRole().name().equals("ADMIN"))
                .orElse(false);
        if (job.getStatus() != JobStatus.PUBLISHED && job.getStatus() != JobStatus.CLOSED && !ownerView) throw ApiException.notFound("Job");
        if (!ownerView) jobs.incrementViews(job.getId());
        var c = job.getCompany();
        var isSaved = viewerId != null && saved.existsById(new SavedJob.Key(viewerId, job.getId()));
        var hasApplied = viewerId != null && applications.existsByJobIdAndCandidateId(job.getId(), viewerId);
        return new JobDetail(job.getId(), job.getSlug(), job.getTitle(), job.getSummary(), job.getDescription(),
                job.getResponsibilities(), job.getRequirements(), job.getBenefits(), job.skillList(), JobMapper.ref(c),
                c.getTagline(), c.getSizeRange(), c.getHeadquarters(), job.getCategory(), job.getCategory().label(),
                job.getEmploymentType(), job.getWorkMode(), job.getExperienceLevel(), job.getLocation(), job.getSalaryMin(),
                job.getSalaryMax(), job.getSalaryCurrency(), job.getOpenings(), job.getStatus(), job.isFeatured(),
                job.getPublishedAt(), job.getExpiresAt(), job.getViewCount() + (ownerView ? 0 : 1),
                applications.countByJobId(job.getId()), responsiveness.forCompany(c.getId()), salaries.compare(job),
                isSaved, hasApplied);
    }

    @Transactional(readOnly = true)
    public List<Job> similar(String slug) {
        var job = jobs.findBySlug(slug).orElseThrow(() -> ApiException.notFound("Job"));
        var skills = catalog.canonicalAll(job.skillList());
        return jobs.findByStatus(JobStatus.PUBLISHED).stream()
                .filter(j -> !j.getId().equals(job.getId()) && j.isOpen())
                .sorted((a, b) -> Double.compare(similarity(b, job, skills), similarity(a, job, skills)))
                .limit(4).toList();
    }

    private double similarity(Job candidate, Job base, List<String> skills) {
        var other = catalog.canonicalAll(candidate.skillList());
        var overlap = other.stream().filter(skills::contains).count();
        return overlap * 2 + (candidate.getCategory() == base.getCategory() ? 3 : 0)
                + (candidate.getExperienceLevel() == base.getExperienceLevel() ? 1 : 0);
    }

    @Transactional
    public void report(String slug, Long reporterId, ReportRequest req) {
        var job = jobs.findBySlug(slug).orElseThrow(() -> ApiException.notFound("Job"));
        var report = new JobReport();
        report.setJob(job);
        report.setReporterId(reporterId);
        report.setReason(req.reason());
        report.setDetails(req.details());
        reports.save(report);
    }

    // ---------- employer

    private User employer(Long userId) {
        var user = users.findById(userId).orElseThrow(() -> ApiException.notFound("User"));
        if (user.getCompany() == null) throw ApiException.forbidden("Your account is not linked to a company");
        return user;
    }

    public Job owned(Long userId, Long jobId) {
        var user = employer(userId);
        var job = jobs.findById(jobId).orElseThrow(() -> ApiException.notFound("Job"));
        if (!job.getCompany().getId().equals(user.getCompany().getId())) throw ApiException.notFound("Job");
        return job;
    }

    @Transactional(readOnly = true)
    public List<EmployerJobRow> listForEmployer(Long userId) {
        var user = employer(userId);
        return jobs.findByCompanyIdOrderByCreatedAtDesc(user.getCompany().getId()).stream().map(j -> {
            var counts = applications.stageCountsForJob(j.getId());
            var total = counts.stream().mapToLong(ApplicationRepository.StageCount::getTotal).sum();
            var fresh = counts.stream().filter(c -> c.getStage() == ApplicationStage.APPLIED).mapToLong(ApplicationRepository.StageCount::getTotal).sum();
            return new EmployerJobRow(j.getId(), j.getSlug(), j.getTitle(), j.getStatus(), j.getLocation(), j.getWorkMode(),
                    j.getCreatedAt(), j.getPublishedAt(), j.getExpiresAt(), total, fresh, j.getViewCount(), j.getModerationNote());
        }).toList();
    }

    @Transactional(readOnly = true)
    public EmployerJobView get(Long userId, Long jobId) {
        return JobMapper.employerView(owned(userId, jobId));
    }

    @Transactional
    public EmployerJobView create(Long userId, JobForm form) {
        var user = employer(userId);
        var job = new Job();
        job.setCompany(user.getCompany());
        job.setPostedBy(user);
        job.setSlug(uniqueSlug(form.title() + " " + user.getCompany().getName()));
        apply(job, form);
        jobs.save(job);
        if (form.publish()) submit(job);
        events.publishEvent(new JobChangedEvent(job.getId(), job.getStatus(), job.getStatus() == JobStatus.PUBLISHED));
        return JobMapper.employerView(job);
    }

    @Transactional
    public EmployerJobView update(Long userId, Long jobId, JobForm form) {
        var job = owned(userId, jobId);
        if (job.getStatus() == JobStatus.REJECTED) job.setStatus(JobStatus.DRAFT);
        apply(job, form);
        var wasPublished = job.getStatus() == JobStatus.PUBLISHED;
        if (form.publish() && (job.getStatus() == JobStatus.DRAFT || job.getStatus() == JobStatus.CLOSED)) submit(job);
        events.publishEvent(new JobChangedEvent(job.getId(), job.getStatus(), !wasPublished && job.getStatus() == JobStatus.PUBLISHED));
        return JobMapper.employerView(job);
    }

    @Transactional
    public EmployerJobView changeStatus(Long userId, Long jobId, String action) {
        var job = owned(userId, jobId);
        var before = job.getStatus();
        switch (action) {
            case "submit", "reopen" -> {
                if (before == JobStatus.PUBLISHED || before == JobStatus.PENDING_REVIEW) throw ApiException.conflict("This job is already " + before.name().toLowerCase().replace('_', ' '));
                submit(job);
            }
            case "close" -> {
                if (before != JobStatus.PUBLISHED) throw ApiException.conflict("Only published jobs can be closed");
                job.setStatus(JobStatus.CLOSED);
            }
            default -> throw ApiException.badRequest("Unknown action " + action);
        }
        events.publishEvent(new JobChangedEvent(job.getId(), job.getStatus(), job.getStatus() == JobStatus.PUBLISHED && before != JobStatus.PUBLISHED));
        return JobMapper.employerView(job);
    }

    @Transactional
    public EmployerJobView duplicate(Long userId, Long jobId) {
        var src = owned(userId, jobId);
        var copy = new Job();
        copy.setCompany(src.getCompany());
        copy.setPostedBy(src.getPostedBy());
        copy.setSlug(uniqueSlug(src.getTitle() + " " + src.getCompany().getName()));
        copy.setTitle(src.getTitle());
        copy.setSummary(src.getSummary());
        copy.setDescription(src.getDescription());
        copy.setResponsibilities(src.getResponsibilities());
        copy.setRequirements(src.getRequirements());
        copy.setBenefits(src.getBenefits());
        copy.setSkills(src.getSkills());
        copy.setCategory(src.getCategory());
        copy.setEmploymentType(src.getEmploymentType());
        copy.setWorkMode(src.getWorkMode());
        copy.setExperienceLevel(src.getExperienceLevel());
        copy.setLocation(src.getLocation());
        copy.setSalaryMin(src.getSalaryMin());
        copy.setSalaryMax(src.getSalaryMax());
        copy.setOpenings(src.getOpenings());
        copy.setStatus(JobStatus.DRAFT);
        return JobMapper.employerView(jobs.save(copy));
    }

    @Transactional
    public void delete(Long userId, Long jobId) {
        var job = owned(userId, jobId);
        if (applications.countByJobId(jobId) > 0) throw ApiException.conflict("Jobs with applicants cannot be deleted; close the job instead");
        jobs.delete(job);
        events.publishEvent(new JobChangedEvent(jobId, JobStatus.CLOSED, false));
    }

    /** Verified companies publish immediately; others go to the admin review queue. */
    void submit(Job job) {
        if (job.getCompany().isVerified()) publish(job);
        else {
            job.setStatus(JobStatus.PENDING_REVIEW);
            job.setModerationNote(null);
        }
    }

    public static void publish(Job job) {
        job.setStatus(JobStatus.PUBLISHED);
        job.setModerationNote(null);
        job.setPublishedAt(Instant.now());
        if (job.getExpiresAt() == null || job.getExpiresAt().isBefore(LocalDate.now())) {
            job.setExpiresAt(LocalDate.now().plusDays(DEFAULT_LIFETIME_DAYS));
        }
    }

    private void apply(Job job, JobForm f) {
        job.setTitle(f.title().trim());
        job.setSummary(blankToNull(f.summary()));
        job.setDescription(f.description().trim());
        job.setResponsibilities(blankToNull(f.responsibilities()));
        job.setRequirements(blankToNull(f.requirements()));
        job.setBenefits(blankToNull(f.benefits()));
        job.setSkills(Csv.join(catalog.canonicalAll(f.skills())));
        job.setCategory(f.category());
        job.setEmploymentType(f.employmentType());
        job.setWorkMode(f.workMode());
        job.setExperienceLevel(f.level());
        job.setLocation(f.location().trim());
        job.setSalaryMin(f.salaryMin());
        job.setSalaryMax(f.salaryMax());
        job.setOpenings(f.openings() == null ? 1 : f.openings());
        if (f.expiresAt() != null) job.setExpiresAt(f.expiresAt());
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private String uniqueSlug(String text) {
        var base = Slugs.of(text);
        var slug = base;
        for (int i = 2; jobs.existsBySlug(slug); i++) slug = base + "-" + i;
        return slug;
    }
}
