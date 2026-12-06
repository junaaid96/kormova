package dev.kormova.admin;

import dev.kormova.ai.BiasChecker;
import dev.kormova.common.ApiException;
import dev.kormova.common.PageResponse;
import dev.kormova.company.Company;
import dev.kormova.company.CompanyRepository;
import dev.kormova.job.*;
import dev.kormova.notification.NotificationService;
import dev.kormova.user.AuthDtos.UserView;
import dev.kormova.user.Role;
import dev.kormova.user.UserRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/** Trust & safety: job moderation (with automated inclusivity pre-screen), company verification, users, reports. */
@Service
public class AdminService {
    private final JobRepository jobs;
    private final CompanyRepository companies;
    private final UserRepository users;
    private final JobReportRepository reports;
    private final BiasChecker bias;
    private final NotificationService notifications;
    private final ApplicationEventPublisher events;

    public AdminService(JobRepository jobs, CompanyRepository companies, UserRepository users, JobReportRepository reports,
                        BiasChecker bias, NotificationService notifications, ApplicationEventPublisher events) {
        this.jobs = jobs;
        this.companies = companies;
        this.users = users;
        this.reports = reports;
        this.bias = bias;
        this.notifications = notifications;
        this.events = events;
    }

    public record PendingJob(Long id, String slug, String title, String companyName, boolean companyVerified, String postedBy,
                             Instant createdAt, String location, String summary, int inclusivityScore, String inclusivityLabel,
                             List<String> flags, boolean salaryPublished) {
    }

    public record CompanyRow(Long id, String slug, String name, String industry, String headquarters, boolean verified,
                             long openJobs, long team, Instant createdAt) {
    }

    public record UserRow(UserView user, boolean active, Instant createdAt, Instant lastLoginAt) {
    }

    public record ReportRow(Long id, String jobSlug, String jobTitle, String companyName, String reason, String details,
                            Instant createdAt, String jobStatus) {
    }

    @Transactional(readOnly = true)
    public List<PendingJob> pending() {
        return jobs.findByStatusOrderByCreatedAtAsc(JobStatus.PENDING_REVIEW, PageRequest.of(0, 50)).stream().map(j -> {
            var text = String.join("\n", j.getTitle(), nz(j.getSummary()), j.getDescription(), nz(j.getResponsibilities()), nz(j.getRequirements()));
            var report = bias.check(text, j.getSalaryMin() != null || j.getSalaryMax() != null);
            var flags = report.issues().stream().filter(i -> i.severity() != BiasChecker.Severity.INFO).map(i -> i.category() + ": " + i.phrase()).distinct().limit(6).toList();
            return new PendingJob(j.getId(), j.getSlug(), j.getTitle(), j.getCompany().getName(), j.getCompany().isVerified(),
                    j.getPostedBy().getFullName(), j.getCreatedAt(), j.getLocation(), j.getSummary(), report.score(), report.label(), flags,
                    j.getSalaryMin() != null || j.getSalaryMax() != null);
        }).toList();
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }

    @Transactional
    public void approve(Long jobId) {
        var job = jobs.findById(jobId).orElseThrow(() -> ApiException.notFound("Job"));
        if (job.getStatus() != JobStatus.PENDING_REVIEW) throw ApiException.conflict("Only jobs awaiting review can be approved");
        JobService.publish(job);
        notifications.notify(job.getPostedBy().getId(), "MODERATION", "Your job is live: " + job.getTitle(), "Approved by the Kormova team", "/jobs/" + job.getSlug());
        events.publishEvent(new JobChangedEvent(job.getId(), JobStatus.PUBLISHED, true));
    }

    @Transactional
    public void reject(Long jobId, String note) {
        var job = jobs.findById(jobId).orElseThrow(() -> ApiException.notFound("Job"));
        if (job.getStatus() != JobStatus.PENDING_REVIEW) throw ApiException.conflict("Only jobs awaiting review can be rejected");
        job.setStatus(JobStatus.REJECTED);
        job.setModerationNote(note);
        notifications.notify(job.getPostedBy().getId(), "MODERATION", "Changes needed: " + job.getTitle(), note, "/employer/jobs/" + job.getId() + "/edit");
    }

    @Transactional(readOnly = true)
    public List<CompanyRow> companies() {
        return companies.findAll().stream()
                .sorted((a, b) -> Boolean.compare(a.isVerified(), b.isVerified()) != 0 ? Boolean.compare(a.isVerified(), b.isVerified()) : b.getCreatedAt().compareTo(a.getCreatedAt()))
                .map(c -> new CompanyRow(c.getId(), c.getSlug(), c.getName(), c.getIndustry(), c.getHeadquarters(), c.isVerified(),
                        jobs.countByCompanyIdAndStatus(c.getId(), JobStatus.PUBLISHED), users.findByCompanyId(c.getId()).size(), c.getCreatedAt()))
                .toList();
    }

    @Transactional
    public void verify(Long companyId, boolean verified) {
        Company c = companies.findById(companyId).orElseThrow(() -> ApiException.notFound("Company"));
        c.setVerified(verified);
        if (verified) users.findByCompanyId(companyId).forEach(u -> notifications.notify(u.getId(), "MODERATION",
                c.getName() + " is now verified", "Your jobs will be published instantly and show a verified badge.", "/employer/company"));
    }

    @Transactional(readOnly = true)
    public PageResponse<UserRow> users(Role role, String q, int page) {
        var result = users.search(role, q == null || q.isBlank() ? null : q.trim(), PageRequest.of(Math.max(0, page), 20));
        return PageResponse.of(result, u -> new UserRow(UserView.of(u), u.isActive(), u.getCreatedAt(), u.getLastLoginAt()));
    }

    @Transactional
    public void setActive(Long adminId, Long userId, boolean active) {
        if (adminId.equals(userId)) throw ApiException.badRequest("You cannot suspend yourself");
        var u = users.findById(userId).orElseThrow(() -> ApiException.notFound("User"));
        if (u.getRole() == Role.ADMIN) throw ApiException.forbidden("Admins cannot be suspended here");
        u.setActive(active);
    }

    @Transactional(readOnly = true)
    public List<ReportRow> reports() {
        return reports.findByStatusWithJob(JobReport.Status.OPEN).stream().map(r -> new ReportRow(r.getId(), r.getJob().getSlug(),
                r.getJob().getTitle(), r.getJob().getCompany().getName(), r.getReason(), r.getDetails(), r.getCreatedAt(),
                r.getJob().getStatus().name())).toList();
    }

    @Transactional
    public void resolveReport(Long reportId, boolean closeJob) {
        var r = reports.findById(reportId).orElseThrow(() -> ApiException.notFound("Report"));
        r.setStatus(closeJob ? JobReport.Status.RESOLVED : JobReport.Status.DISMISSED);
        r.setResolvedAt(Instant.now());
        if (closeJob && r.getJob().getStatus() == JobStatus.PUBLISHED) {
            r.getJob().setStatus(JobStatus.CLOSED);
            r.getJob().setModerationNote("Closed by moderators after a report: " + r.getReason());
            events.publishEvent(new JobChangedEvent(r.getJob().getId(), JobStatus.CLOSED, false));
        }
    }
}
