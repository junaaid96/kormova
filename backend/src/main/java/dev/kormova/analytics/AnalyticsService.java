package dev.kormova.analytics;

import dev.kormova.ai.AiGateway;
import dev.kormova.ai.SkillCatalog;
import dev.kormova.alert.JobAlertRepository;
import dev.kormova.analytics.AnalyticsDtos.*;
import dev.kormova.application.ApplicationRepository;
import dev.kormova.application.ApplicationService;
import dev.kormova.application.ApplicationStage;
import dev.kormova.common.ApiException;
import dev.kormova.common.Csv;
import dev.kormova.company.CompanyRepository;
import dev.kormova.insights.ResponsivenessService;
import dev.kormova.interview.Interview;
import dev.kormova.interview.InterviewRepository;
import dev.kormova.job.*;
import dev.kormova.job.JobReport;
import dev.kormova.notification.StreamService;
import dev.kormova.profile.ProfileService;
import dev.kormova.ai.match.MatchService;
import dev.kormova.user.Role;
import dev.kormova.user.UserRepository;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class AnalyticsService {
    private final JdbcClient jdbc;
    private final SeriesQueries series;
    private final UserRepository users;
    private final CompanyRepository companies;
    private final JobRepository jobs;
    private final JobReportRepository reports;
    private final ApplicationRepository applications;
    private final ApplicationService applicationService;
    private final InterviewRepository interviews;
    private final SavedJobRepository saved;
    private final JobAlertRepository alerts;
    private final ProfileService profiles;
    private final MatchService match;
    private final JobSearchService search;
    private final ResponsivenessService responsiveness;
    private final SkillCatalog catalog;
    private final StreamService stream;
    private final AiGateway ai;

    public AnalyticsService(JdbcClient jdbc, SeriesQueries series, UserRepository users, CompanyRepository companies, JobRepository jobs,
                            JobReportRepository reports, ApplicationRepository applications, ApplicationService applicationService,
                            InterviewRepository interviews, SavedJobRepository saved, JobAlertRepository alerts, ProfileService profiles,
                            MatchService match, JobSearchService search, ResponsivenessService responsiveness, SkillCatalog catalog,
                            StreamService stream, AiGateway ai) {
        this.jdbc = jdbc;
        this.series = series;
        this.users = users;
        this.companies = companies;
        this.jobs = jobs;
        this.reports = reports;
        this.applications = applications;
        this.applicationService = applicationService;
        this.interviews = interviews;
        this.saved = saved;
        this.alerts = alerts;
        this.profiles = profiles;
        this.match = match;
        this.search = search;
        this.responsiveness = responsiveness;
        this.catalog = catalog;
        this.stream = stream;
        this.ai = ai;
    }

    // ---------- candidate

    @Transactional
    public CandidateDashboard candidate(Long userId) {
        var apps = applicationService.mine(userId);
        var byStage = Arrays.stream(ApplicationStage.values())
                .map(s -> new LabelValue(s.name(), s.label(), apps.stream().filter(a -> a.stage() == s).count()))
                .filter(l -> l.value() > 0).toList();
        var upcoming = interviews.findForCandidate(userId).stream()
                .filter(i -> i.getStatus() == Interview.Status.SCHEDULED && i.getScheduledAt().isAfter(Instant.now())).count();
        var appliedIds = apps.stream().map(a -> a.job().id()).collect(Collectors.toSet());
        var open = jobs.findByStatus(JobStatus.PUBLISHED).stream().filter(j -> j.isOpen() && !appliedIds.contains(j.getId())).toList();
        var scores = match.scores(userId, open);
        var top = open.stream().sorted(Comparator.comparing((Job j) -> scores.getOrDefault(j.getId(), 0)).reversed()).limit(6).toList();
        return new CandidateDashboard(apps.size(), apps.stream().filter(a -> a.stage().isActive()).count(), upcoming,
                apps.stream().filter(a -> a.stage() == ApplicationStage.OFFER || a.stage() == ApplicationStage.HIRED).count(),
                saved.countByUserId(userId), alerts.findByUserIdOrderByCreatedAtDesc(userId).size(),
                profiles.view(userId).completeness(), byStage, search.personalize(top, userId, scores),
                apps.stream().limit(5).toList());
    }

    // ---------- employer

    @Transactional(readOnly = true)
    public EmployerAnalytics employer(Long userId) {
        var user = users.findById(userId).orElseThrow(() -> ApiException.notFound("User"));
        if (user.getCompany() == null) throw ApiException.forbidden("Your account is not linked to a company");
        var companyId = user.getCompany().getId();
        var params = Map.<String, Object>of("c", companyId);
        var companyJobs = jobs.findByCompanyIdOrderByCreatedAtDesc(companyId);
        var apps = applications.findForCompany(companyId);
        var weekAgo = Instant.now().minus(7, ChronoUnit.DAYS);
        var upcoming = interviews.findForCompany(companyId).stream()
                .filter(i -> i.getStatus() == Interview.Status.SCHEDULED && i.getScheduledAt().isAfter(Instant.now())).count();
        var avgMatch = apps.stream().filter(a -> a.getMatchScore() != null).mapToInt(a -> a.getMatchScore()).average();
        var daysToHire = jdbc.sql("""
                        select avg(extract(epoch from (e.created_at - a.created_at)) / 86400.0)
                        from application_events e join applications a on a.id = e.application_id join jobs j on j.id = a.job_id
                        where j.company_id = :c and e.to_stage = 'HIRED'""").params(params).query(Double.class).optional().orElse(null);
        var reached = jdbc.sql("""
                        select e.to_stage s, count(distinct e.application_id) n
                        from application_events e join applications a on a.id = e.application_id join jobs j on j.id = a.job_id
                        where j.company_id = :c group by e.to_stage""").params(params)
                .query((rs, i) -> Map.entry(rs.getString("s"), rs.getLong("n"))).list().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
        var funnel = List.of(ApplicationStage.APPLIED, ApplicationStage.SCREENING, ApplicationStage.INTERVIEW, ApplicationStage.OFFER, ApplicationStage.HIRED)
                .stream().map(s -> new LabelValue(s.name(), s.label(), reached.getOrDefault(s.name(), 0L))).toList();
        var perDay = series.daily(30, "a.created_at", "from applications a join jobs j on j.id = a.job_id where j.company_id = :c", params);
        var perJob = companyJobs.stream().map(j -> {
            var forJob = apps.stream().filter(a -> a.getJob().getId().equals(j.getId())).toList();
            var avg = forJob.stream().filter(a -> a.getMatchScore() != null).mapToInt(a -> a.getMatchScore()).average();
            var conversion = j.getViewCount() == 0 ? 0 : Math.round(1000.0 * forJob.size() / j.getViewCount()) / 10.0;
            return new JobPerformance(j.getId(), j.getTitle(), j.getStatus().name(), j.getViewCount(), forJob.size(), conversion,
                    avg.isPresent() ? (int) Math.round(avg.getAsDouble()) : null,
                    forJob.stream().filter(a -> a.getStage() == ApplicationStage.HIRED).count());
        }).toList();
        var skillCounts = new HashMap<String, Long>();
        jdbc.sql("select p.skills from candidate_profiles p where p.user_id in (select a.candidate_id from applications a join jobs j on j.id = a.job_id where j.company_id = :c)")
                .params(params).query(String.class).list()
                .forEach(s -> catalog.canonicalAll(Csv.split(s)).forEach(k -> skillCounts.merge(k, 1L, Long::sum)));
        var topSkills = skillCounts.entrySet().stream().sorted(Map.Entry.<String, Long>comparingByValue().reversed()).limit(8)
                .map(e -> new LabelValue(e.getKey(), e.getKey(), e.getValue())).toList();
        return new EmployerAnalytics(companyJobs.stream().filter(Job::isOpen).count(), apps.size(),
                apps.stream().filter(a -> a.getCreatedAt().isAfter(weekAgo)).count(), upcoming,
                apps.stream().filter(a -> a.getStage() == ApplicationStage.HIRED).count(),
                avgMatch.isPresent() ? (int) Math.round(avgMatch.getAsDouble()) : null,
                daysToHire == null ? null : Math.round(daysToHire * 10) / 10.0, responsiveness.forCompany(companyId),
                funnel, perDay, perJob, topSkills, companyJobs.stream().filter(j -> j.getStatus() == JobStatus.PENDING_REVIEW).count());
    }

    // ---------- admin

    @Transactional(readOnly = true)
    public AdminDashboard admin() {
        var signups = series.daily(30, "u.created_at", "from users u where true", Map.of());
        var appsPerDay = series.daily(30, "a.created_at", "from applications a where true", Map.of());
        var byCategory = jdbc.sql("select category k, count(*) n from jobs where status = 'PUBLISHED' group by category order by n desc")
                .query((rs, i) -> new LabelValue(rs.getString("k"), JobCategory.valueOf(rs.getString("k")).label(), rs.getLong("n"))).list();
        var byStatus = Arrays.stream(JobStatus.values()).map(s -> new LabelValue(s.name(), s.name().replace('_', ' ').toLowerCase(), jobs.countByStatus(s))).toList();
        var stageCounts = applications.stageCounts().stream().collect(Collectors.toMap(ApplicationRepository.StageCount::getStage, ApplicationRepository.StageCount::getTotal));
        var pipeline = Arrays.stream(ApplicationStage.values()).map(s -> new LabelValue(s.name(), s.label(), stageCounts.getOrDefault(s, 0L))).toList();
        return new AdminDashboard(users.countByRole(Role.CANDIDATE), users.countByRole(Role.EMPLOYER), companies.count(),
                companies.count() - companies.countByVerifiedFalse(), jobs.countByStatus(JobStatus.PUBLISHED),
                jobs.countByStatus(JobStatus.PENDING_REVIEW), applications.count(), stageCounts.getOrDefault(ApplicationStage.HIRED, 0L),
                reports.countByStatus(JobReport.Status.OPEN), signups, appsPerDay, byCategory, byStatus, pipeline,
                stream.connectedUsers(), ai.chatModelName(), ai.embeddingModelName(), ai.chatAvailable(), ai.embeddingAvailable());
    }
}
